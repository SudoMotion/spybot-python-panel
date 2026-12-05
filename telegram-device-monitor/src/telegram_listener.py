"""Telegram Bot API long-polling listener with channel verification and auto-reconnect."""

import asyncio
import logging
import random
from typing import Any, Dict, List, Optional
from datetime import datetime, timezone

from src.config import AppConfig
from src.http_client import AsyncHttpClient, HttpResponse
from src.models import TelegramMessage

logger = logging.getLogger("telegram_monitor.telegram")


class TelegramPollingListener:
    """Monitors Telegram channel posts via long polling with robust reconnect logic."""

    def __init__(
        self,
        config: AppConfig,
        message_queue: asyncio.Queue,
        http_client: Optional[AsyncHttpClient] = None
    ):
        self.config = config
        self.queue = message_queue
        self.http_client = http_client or AsyncHttpClient(
            default_timeout=float(config.telegram_polling_timeout + 15)
        )
        self._owns_client = http_client is None
        self._running = False
        self._last_update_id = 0
        self._base_api_url = f"https://api.telegram.org/bot{self.config.telegram_bot_token}"

    async def verify_bot_token(self) -> bool:
        """Verify the bot token by calling getMe before starting polling."""
        url = f"{self._base_api_url}/getMe"
        try:
            logger.info("Verifying Telegram bot credentials...")
            resp = await self.http_client.get(url, timeout=10.0)
            if resp.status_code == 200:
                data = resp.json()
                if data.get("ok"):
                    bot_username = data.get("result", {}).get("username", "Unknown")
                    logger.info("Telegram authentication successful! Bot: @%s", bot_username)
                    return True

            if resp.status_code == 401:
                logger.critical(
                    "Telegram Bot Token is INVALID (HTTP 401 Unauthorized). "
                    "Please check TELEGRAM_BOT_TOKEN in .env"
                )
                return False

            logger.error("Telegram getMe check failed (HTTP %d): %s", resp.status_code, resp.text[:200])
            return False
        except Exception as e:
            logger.warning("Could not pre-verify Telegram bot credentials (%s). Will attempt polling anyway.", e)
            return True

    def _extract_telegram_message(self, update: Dict[str, Any]) -> Optional[TelegramMessage]:
        """Extract a TelegramMessage dataclass from an update object."""
        # Channel posts arrive under 'channel_post' or 'edited_channel_post'
        # Group/private messages arrive under 'message'
        raw_msg = (
            update.get("channel_post") or
            update.get("message") or
            update.get("edited_channel_post")
        )
        if not raw_msg or not isinstance(raw_msg, dict):
            return None

        msg_id = raw_msg.get("message_id")
        chat = raw_msg.get("chat", {})
        chat_id = chat.get("id")
        if msg_id is None or chat_id is None:
            return None

        # Text can be in 'text' or 'caption' (if sent with an image/attachment)
        text = raw_msg.get("text") or raw_msg.get("caption") or ""

        # Parse date if available
        msg_date_ts = raw_msg.get("date")
        if msg_date_ts:
            dt = datetime.fromtimestamp(msg_date_ts, tz=timezone.utc)
        else:
            dt = datetime.now(timezone.utc)

        return TelegramMessage(
            message_id=int(msg_id),
            chat_id=int(chat_id),
            chat_title=chat.get("title"),
            chat_username=chat.get("username"),
            text=text,
            timestamp=dt,
            raw_payload=raw_msg
        )

    async def _fetch_updates(self) -> List[Dict[str, Any]]:
        """Fetch updates from Telegram getUpdates API endpoint."""
        url = f"{self._base_api_url}/getUpdates"
        params = {
            "timeout": self.config.telegram_polling_timeout,
            "allowed_updates": '["channel_post", "message", "edited_channel_post"]',
        }
        if self._last_update_id > 0:
            params["offset"] = self._last_update_id + 1

        resp: HttpResponse = await self.http_client.get(
            url,
            params=params,
            timeout=float(self.config.telegram_polling_timeout + 15)
        )

        if resp.status_code == 200:
            data = resp.json()
            if data.get("ok"):
                return data.get("result", [])
            else:
                logger.error("Telegram API error response: %s", data.get("description", "Unknown error"))
                return []

        if resp.status_code == 429:
            # Rate limited by Telegram
            data = resp.json() if resp.text else {}
            retry_after = data.get("parameters", {}).get("retry_after", 10)
            logger.warning("Telegram rate limit encountered (HTTP 429). Backing off for %ds...", retry_after)
            await asyncio.sleep(retry_after)
            return []

        if resp.status_code == 409:
            logger.warning(
                "Telegram conflict (HTTP 409): Another bot instance or webhook is active. "
                "Ensure only one listener instance runs."
            )
            await asyncio.sleep(5.0)
            return []

        logger.warning("Telegram getUpdates returned HTTP %d: %s", resp.status_code, resp.text[:200])
        return []

    async def start_polling(self) -> None:
        """Start long-polling loop with automatic reconnect and error recovery."""
        self._running = True
        current_reconnect_delay = self.config.telegram_reconnect_initial_delay

        logger.info(
            "Starting Telegram polling for channel: %s (polling_timeout=%ds)",
            self.config.telegram_channel_id,
            self.config.telegram_polling_timeout
        )

        while self._running:
            try:
                updates = await self._fetch_updates()
                # On successful response, reset reconnect backoff
                current_reconnect_delay = self.config.telegram_reconnect_initial_delay

                for update in updates:
                    update_id = update.get("update_id", 0)
                    if update_id > self._last_update_id:
                        self._last_update_id = update_id

                    msg = self._extract_telegram_message(update)
                    if msg:
                        logger.info(
                            "⚡ [LIVE FETCH] Update #%s (Msg #%s) fetched live from channel %s: %s",
                            update_id,
                            msg.message_id,
                            msg.chat_id,
                            repr(msg.text[:50])
                        )
                        print(
                            f"📥 [LIVE FETCH] Update #{update_id} (Message #{msg.message_id}) fetched live from channel {msg.chat_id}",
                            flush=True
                        )
                        try:
                            # Non-blocking put with backpressure protection
                            self.queue.put_nowait(msg)
                        except asyncio.QueueFull:
                            logger.error(
                                "Event queue is full (size=%d). Dropping message_id=%d to prevent memory exhaustion.",
                                self.queue.qsize(),
                                msg.message_id
                            )

            except asyncio.CancelledError:
                logger.info("Telegram polling task cancelled, shutting down gracefully...")
                break

            except Exception as ex:
                if not self._running:
                    break
                logger.warning(
                    "Telegram polling error (%s: %s). Reconnecting in %.1fs...",
                    type(ex).__name__,
                    ex,
                    current_reconnect_delay
                )
                await asyncio.sleep(current_reconnect_delay)
                # Exponential backoff up to max delay with slight jitter
                current_reconnect_delay = min(
                    self.config.telegram_reconnect_max_delay,
                    (current_reconnect_delay * 1.5) + random.uniform(0.1, 0.5)
                )

        logger.info("Telegram polling stopped.")

    def stop(self) -> None:
        """Signal polling loop to terminate."""
        self._running = False

    async def close(self) -> None:
        """Clean up HTTP client resources."""
        self.stop()
        if self._owns_client and self.http_client:
            await self.http_client.close()
