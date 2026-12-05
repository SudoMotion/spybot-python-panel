"""Main application coordinator and lifecycle management."""

import asyncio
import logging
import signal
import sys
from typing import Optional

from src.config import AppConfig, ConfigurationError
from src.logger import setup_logger
from src.panel_client import AdminPanelClient
from src.queue_worker import EventQueueWorker
from src.telegram_listener import TelegramPollingListener

logger = logging.getLogger("telegram_monitor.app")


class Application:
    """Coordinates lifecycle, background tasks, and graceful shutdown."""

    def __init__(self, config: Optional[AppConfig] = None):
        self.config = config or AppConfig.from_env()
        self.queue: asyncio.Queue = asyncio.Queue(maxsize=self.config.event_queue_max_size)

        # Components
        self.panel_client: Optional[AdminPanelClient] = None
        self.telegram_listener: Optional[TelegramPollingListener] = None
        self.worker: Optional[EventQueueWorker] = None

        # Background task references
        self._listener_task: Optional[asyncio.Task] = None
        self._worker_task: Optional[asyncio.Task] = None
        self._shutdown_event = asyncio.Event()

    async def initialize(self) -> None:
        """Initialize all sub-components and verify connectivity."""
        secrets_to_mask = [
            self.config.telegram_bot_token,
            self.config.panel_api_key,
        ]
        setup_logger(
            name="telegram_monitor",
            level=self.config.log_level,
            log_format=self.config.log_format,
            secrets_to_mask=secrets_to_mask,
        )

        logger.info("Initializing Telegram Device Connection Status Monitor v1.0.0")
        logger.info("Telegram Bot Token: %s", self.config.masked_bot_token())
        logger.info("Monitored Channel:  %s", self.config.telegram_channel_id)
        logger.info("Panel API URL:      %s", self.config.panel_api_url)
        logger.info("Panel Auth Scheme:  %s (%s)", self.config.panel_auth_scheme, self.config.panel_auth_header_name)
        logger.info("Success Keywords:   %s", ", ".join(self.config.success_keywords))

        self.panel_client = AdminPanelClient(self.config)
        self.telegram_listener = TelegramPollingListener(
            config=self.config,
            message_queue=self.queue
        )
        self.worker = EventQueueWorker(
            config=self.config,
            message_queue=self.queue,
            panel_client=self.panel_client
        )

        # Pre-verify Telegram Bot credentials
        await self.telegram_listener.verify_bot_token()

    def _setup_signal_handlers(self) -> None:
        """Register signal handlers for SIGINT and SIGTERM."""
        loop = asyncio.get_running_loop()

        def _handle_signal(sig_name: str) -> None:
            logger.info("Received shutdown signal (%s). Initiating graceful shutdown...", sig_name)
            self._shutdown_event.set()

        for sig in (signal.SIGINT, signal.SIGTERM):
            try:
                loop.add_signal_handler(sig, lambda s=sig.name: _handle_signal(s))
            except NotImplementedError:
                # Windows event loop fallback
                signal.signal(sig, lambda s, f, name=sig.name: _handle_signal(name))

    async def run(self) -> None:
        """Execute the main application loop until shutdown signal."""
        await self.initialize()
        self._setup_signal_handlers()

        logger.info("Starting background tasks...")
        assert self.telegram_listener is not None
        assert self.worker is not None

        self._worker_task = asyncio.create_task(self.worker.start())
        self._listener_task = asyncio.create_task(self.telegram_listener.start_polling())

        logger.info("Monitor is running and actively watching for device connection events.")

        # Wait until shutdown signal is received
        await self._shutdown_event.wait()
        await self.shutdown()

    async def shutdown(self) -> None:
        """Perform orderly, graceful shutdown of all tasks and network connections."""
        logger.info("Commencing graceful shutdown sequence...")

        # 1. Stop Telegram Polling
        if self.telegram_listener:
            self.telegram_listener.stop()
        if self._listener_task and not self._listener_task.done():
            self._listener_task.cancel()
            try:
                await self._listener_task
            except asyncio.CancelledError:
                pass

        # 2. Stop queue worker and drain pending messages
        if self.worker:
            self.worker.stop()
        if self._worker_task and not self._worker_task.done():
            self._worker_task.cancel()
            try:
                await self._worker_task
            except asyncio.CancelledError:
                pass

        # 3. Close HTTP clients
        if self.telegram_listener:
            await self.telegram_listener.close()
        if self.panel_client:
            await self.panel_client.close()

        logger.info("All services shut down cleanly. Exiting.")


async def main() -> None:
    """Application entry point."""
    try:
        app = Application()
        await app.run()
    except ConfigurationError as ce:
        print(f"\n[CONFIGURATION ERROR]\n{ce}\n", file=sys.stderr)
        print("Please check your .env file or environment variables.", file=sys.stderr)
        sys.exit(1)
    except Exception as e:
        logger.critical("Fatal application error: %s", e, exc_info=True)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
