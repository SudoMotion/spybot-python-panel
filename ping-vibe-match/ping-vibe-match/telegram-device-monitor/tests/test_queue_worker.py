"""Unit tests for EventQueueWorker: message queue processing, deduplication and dispatch."""

import asyncio
import io
import sys
import unittest
from datetime import datetime, timezone

from src.config import AppConfig
from src.dedup import DeduplicationEngine
from src.models import TelegramMessage
from src.panel_client import AdminPanelClient
from src.parser import MessageParser
from src.queue_worker import EventQueueWorker
from tests.test_panel_client import MockHttpClient


class TestEventQueueWorker(unittest.IsolatedAsyncioTestCase):
    async def asyncSetUp(self):
        self.config = AppConfig(
            telegram_bot_token="123456:ABC-DEF",
            telegram_channel_id="-100123",
            panel_api_url="https://panel.internal.example.com/api/v1/devices/events",
            panel_api_key="test_secret",
            panel_max_retries=1,
            dedup_device_window_seconds=10
        )
        self.queue = asyncio.Queue()
        self.mock_http = MockHttpClient()
        self.panel_client = AdminPanelClient(self.config, http_client=self.mock_http)
        self.parser = MessageParser(self.config.success_keywords)
        self.dedup = DeduplicationEngine(cache_ttl_seconds=60, device_window_seconds=10)

        self.worker = EventQueueWorker(
            config=self.config,
            message_queue=self.queue,
            panel_client=self.panel_client,
            parser=self.parser,
            dedup_engine=self.dedup
        )

    def _make_msg(self, text: str, msg_id: int) -> TelegramMessage:
        return TelegramMessage(
            message_id=msg_id,
            chat_id=-100123,
            text=text,
            timestamp=datetime.now(timezone.utc)
        )

    async def test_process_valid_message(self):
        """Valid message should be parsed, notification output, and sent to panel."""
        msg = self._make_msg("Binding Successful\nDevice: A015", msg_id=1)

        # Capture stdout
        old_stdout = sys.stdout
        sys.stdout = io.StringIO()
        try:
            event = await self.worker.process_single_message(msg)
            output = sys.stdout.getvalue()
        finally:
            sys.stdout = old_stdout

        self.assertIsNotNone(event)
        self.assertEqual(event.device_id, "A015")
        self.assertIn("DEVICE CONNECTED SUCCESSFULLY", output)
        self.assertIn("Device: A015", output)
        self.assertIn("Status: CONNECTED", output)

        # Verify panel client received it
        self.assertEqual(len(self.mock_http.call_history), 1)

    async def test_ignore_unrelated_message(self):
        """Unrelated messages should not trigger panel calls or notifications."""
        msg = self._make_msg("Device disconnected from network", msg_id=2)
        event = await self.worker.process_single_message(msg)

        self.assertIsNone(event)
        self.assertEqual(len(self.mock_http.call_history), 0)

    async def test_deduplication_prevents_duplicate_panel_call(self):
        """Duplicate message or duplicate device burst must be dropped."""
        msg1 = self._make_msg("Binding Successful\nDevice: A015", msg_id=10)
        msg2 = self._make_msg("Binding Successful\nDevice: A015", msg_id=11)

        await self.worker.process_single_message(msg1)
        self.assertEqual(len(self.mock_http.call_history), 1)

        # Second message has same device within window -> should be suppressed
        event2 = await self.worker.process_single_message(msg2)
        self.assertIsNone(event2)
        self.assertEqual(len(self.mock_http.call_history), 1)

    async def test_sequential_sms_tags(self):
        """Sequential incoming messages must receive sequential tags SMS 1, SMS 2, SMS 3."""
        # Use dedup_device_window_seconds=0 for live auto-sms posts
        config = AppConfig(
            telegram_bot_token="123456:ABC-DEF",
            telegram_channel_id="-100123",
            panel_api_url="https://panel.internal.example.com/api/v1/devices/events",
            panel_api_key="test_secret",
            panel_max_retries=1,
            dedup_device_window_seconds=0
        )
        mock_http = MockHttpClient()
        panel_client = AdminPanelClient(config, http_client=mock_http)
        worker = EventQueueWorker(
            config=config,
            message_queue=asyncio.Queue(),
            panel_client=panel_client,
            parser=self.parser,
            dedup_engine=DeduplicationEngine(cache_ttl_seconds=60, device_window_seconds=0)
        )

        for i in range(1, 4):
            msg = self._make_msg(f"SMS Sent\nDevice: A015\nStatus: OK", msg_id=100 + i)
            old_stdout = sys.stdout
            sys.stdout = io.StringIO()
            try:
                ev = await worker.process_single_message(msg)
                out = sys.stdout.getvalue()
            finally:
                sys.stdout = old_stdout

            self.assertIsNotNone(ev)
            self.assertEqual(ev.sms_tag, f"SMS {i}")
            self.assertEqual(ev.sms_count, i)
            self.assertIn(f"SMS {i}", out)
            self.assertIn(f"Tag: SMS {i}", out)

        self.assertEqual(len(mock_http.call_history), 3)
        self.assertEqual(mock_http.call_history[0]["json"]["sms_tag"], "SMS 1")
        self.assertEqual(mock_http.call_history[1]["json"]["sms_tag"], "SMS 2")
        self.assertEqual(mock_http.call_history[2]["json"]["sms_tag"], "SMS 3")


if __name__ == "__main__":
    unittest.main()
