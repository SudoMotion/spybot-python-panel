"""Async queue worker decoupling message ingestion from event delivery."""

import asyncio
import logging
from typing import Optional

from src.config import AppConfig
from src.dedup import DeduplicationEngine
from src.formatter import EventFormatter
from src.models import ConnectionEvent, TelegramMessage
from src.panel_client import AdminPanelClient
from src.parser import MessageParser

logger = logging.getLogger("telegram_monitor.worker")


class EventQueueWorker:
    """Processes messages from the queue, extracts connection events,

    enforces deduplication, logs notifications, and dispatches to the Admin Panel.
    """

    def __init__(
        self,
        config: AppConfig,
        message_queue: asyncio.Queue,
        panel_client: AdminPanelClient,
        parser: Optional[MessageParser] = None,
        dedup_engine: Optional[DeduplicationEngine] = None,
    ):
        self.config = config
        self.queue = message_queue
        self.panel_client = panel_client
        self.parser = parser or MessageParser(success_keywords=config.success_keywords)
        self.dedup = dedup_engine or DeduplicationEngine(
            cache_ttl_seconds=config.dedup_cache_ttl_seconds,
            max_cache_size=config.dedup_cache_max_size,
            device_window_seconds=config.dedup_device_window_seconds,
        )
        self.sms_counter: int = 0
        self.device_sms_counters: dict = {}
        self._running = False

    async def process_single_message(self, message: TelegramMessage) -> Optional[ConnectionEvent]:
        """Process a single TelegramMessage through parser, deduplication, and panel transmission."""
        # 1. Parse and extract connection event
        event = self.parser.parse_message(
            message=message,
            authorized_channel_id=self.config.telegram_channel_id
        )
        if not event:
            return None

        # Filter by Target Device (if configured, show only for that device)
        target = getattr(self.config, "target_device_id", "*")
        if target and target != "*":
            if event.device_id.lower() != target.lower():
                logger.debug(
                    "Device '%s' filtered out: only target device '%s' is configured to notify.",
                    event.device_id,
                    target
                )
                return None

        # Check Panel Toggle Button & Timer (if toggle is OFF or timer expired, skip notification)
        if hasattr(self.panel_client, "is_panel_toggle_active"):
            is_active_res = await self.panel_client.is_panel_toggle_active()
            is_active = is_active_res[0] if isinstance(is_active_res, tuple) else is_active_res
            if not is_active:
                logger.info("Panel toggle button is OFF or timer expired. Skipping notification for device %s.", event.device_id)
                return None

        # 2. Check deduplication
        # For SMS events or zero-window config, bypass device-level suppression so consecutive SMS sends are never blocked
        is_sms_event = bool(event.sms_tag or "sms" in (event.detection_keyword or "").lower())
        check_device_id = "" if (is_sms_event or self.config.dedup_device_window_seconds == 0) else event.device_id

        is_dup, reason = await self.dedup.is_duplicate(
            channel_id=event.source_channel,
            message_id=event.raw_message_id,
            device_id=check_device_id
        )
        if is_dup:
            logger.info("Skipping duplicate notification: %s", reason)
            return None

        # 3. Assign sequential live SMS tag (SMS 1, SMS 2, SMS 3...)
        self.sms_counter += 1
        dev_count = self.device_sms_counters.get(event.device_id, 0) + 1
        self.device_sms_counters[event.device_id] = dev_count

        if not event.sms_tag:
            event.sms_tag = f"SMS {self.sms_counter}"
            event.sms_count = self.sms_counter
            event.message = f"Device agent successfully connected [{event.sms_tag}]"
        else:
            if event.sms_count is not None:
                self.sms_counter = max(self.sms_counter, event.sms_count)
            else:
                event.sms_count = self.sms_counter

        # 4. Output live display notification format (Section 5/6 Display with SMS Tag)
        display_text = EventFormatter.format_notification(event)
        # Always output formatted notification immediately
        print(f"\n{display_text}\n", flush=True)

        # Output detailed terminal banner in debug/verbose
        if self.config.log_format != "json":
            banner = EventFormatter.format_banner(event)
            logger.info("Formatted event banner:\n%s", banner)

        # 5. Transmit event to Admin Panel API (Requirement 4)
        delivery_result = await self.panel_client.send_connection_event(event)
        if delivery_result.success:
            logger.info(
                "Event %s [%s] for device %s successfully delivered to Admin Panel (Total SMS Sent: %d)",
                event.event_id,
                event.sms_tag,
                event.device_id,
                self.sms_counter
            )
        else:
            logger.error(
                "Failed to deliver event %s [%s] to Admin Panel: %s",
                event.event_id,
                event.sms_tag,
                delivery_result.error_message
            )

        return event

    async def start(self) -> None:
        """Continuously process messages from the queue."""
        self._running = True
        logger.info("Event queue worker started and listening for incoming messages.")

        while self._running:
            try:
                # Wait for next message with a 1-second timeout to check _running periodically
                try:
                    message: TelegramMessage = await asyncio.wait_for(
                        self.queue.get(), timeout=1.0
                    )
                except asyncio.TimeoutError:
                    continue

                try:
                    await self.process_single_message(message)
                except Exception as ex:
                    logger.error(
                        "Unexpected error while processing message %s: %s",
                        getattr(message, "message_id", "unknown"),
                        ex,
                        exc_info=True
                    )
                finally:
                    self.queue.task_done()

            except asyncio.CancelledError:
                logger.info("Queue worker cancelled. Draining remaining queue items...")
                break

        # Drain remaining items on shutdown
        await self.drain()
        logger.info("Event queue worker terminated cleanly.")

    async def drain(self) -> None:
        """Process any remaining messages in the queue before shutdown."""
        remaining = self.queue.qsize()
        if remaining > 0:
            logger.info("Draining %d pending messages from queue...", remaining)
            while not self.queue.empty():
                try:
                    msg = self.queue.get_nowait()
                    await self.process_single_message(msg)
                    self.queue.task_done()
                except (asyncio.QueueEmpty, Exception) as e:
                    logger.debug("Drain queue exception: %s", e)
                    break

    def stop(self) -> None:
        """Signal queue worker to stop."""
        self._running = False
