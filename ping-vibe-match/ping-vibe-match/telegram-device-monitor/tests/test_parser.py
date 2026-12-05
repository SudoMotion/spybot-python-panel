"""Unit tests for MessageParser: keyword detection, device ID extraction, and filtering."""

import unittest
from datetime import datetime, timezone
from src.models import TelegramMessage
from src.parser import MessageParser


class TestMessageParser(unittest.TestCase):
    def setUp(self):
        self.parser = MessageParser(
            success_keywords=[
                "Binding Successful",
                "Successfully Connected",
                "Module Connected",
                "Agent Connection Successful",
            ]
        )
        self.channel_id = "-1001987654321"

    def _create_message(self, text: str, chat_id: str = "-1001987654321", msg_id: int = 101) -> TelegramMessage:
        return TelegramMessage(
            message_id=msg_id,
            chat_id=int(chat_id) if chat_id.startswith("-") or chat_id.isdigit() else 0,
            chat_title="Device Status Channel",
            chat_username=chat_id if chat_id.startswith("@") else None,
            text=text,
            timestamp=datetime.now(timezone.utc)
        )

    def test_match_standard_keywords(self):
        """Test detection of all required success keywords."""
        keywords = [
            "Binding Successful",
            "binding successful",
            "BINDING SUCCESSFUL",
            "Successfully Connected",
            "Module Connected",
            "Agent Connection Successful",
        ]
        for kw in keywords:
            is_match, matched = self.parser.is_connection_success(f"System alert: {kw} for device A015")
            self.assertTrue(is_match, f"Failed to match keyword: {kw}")
            self.assertIsNotNone(matched)

    def test_extract_device_id_formats(self):
        """Test extraction across variable device ID formats."""
        test_cases = [
            ("Binding Successful\nDevice: A015\nStatus: OK", "A015"),
            ("Successfully Connected - Device ID: DEV-9921", "DEV-9921"),
            ("Module Connected: A015", "A015"),
            ("Agent Connection Successful for device A015.", "A015"),
            ("[A015] Module Connected", "A015"),
            ("Binding Successful [A015]", "A015"),
            ("Device A015 successfully connected to network", "A015"),
            ("Agent ID: AGENT_882 - Binding Successful", "AGENT_882"),
            ("terminal_id: T-4401 | Module Connected", "T-4401"),
            ('{"event": "Module Connected", "device_id": "A015"}', "A015"),
            ('{"status": "Binding Successful", "agentId": "EDGE-NODE-01"}', "EDGE-NODE-01"),
        ]

        for text, expected_id in test_cases:
            msg = self._create_message(text)
            event = self.parser.parse_message(msg, authorized_channel_id=self.channel_id)
            self.assertIsNotNone(event, f"Event should not be None for text: {text}")
            self.assertEqual(event.device_id, expected_id, f"Expected device_id '{expected_id}' from text: {text}")
            self.assertEqual(event.status, "CONNECTED")
            self.assertEqual(event.event_type, "DEVICE_CONNECTION_SUCCESS")

    def test_handle_missing_device_id(self):
        """When keyword matches but device ID cannot be determined, fallback to UNKNOWN_DEVICE safely."""
        text = "Binding Successful! System online."
        msg = self._create_message(text)
        event = self.parser.parse_message(msg, authorized_channel_id=self.channel_id)
        self.assertIsNotNone(event)
        self.assertEqual(event.device_id, "UNKNOWN_DEVICE")
        self.assertEqual(event.status, "CONNECTED")

    def test_ignore_unrelated_messages(self):
        """Unrelated messages should return None and be ignored."""
        unrelated = [
            "Device A015 Disconnected due to timeout",
            "Agent connection failed: authentication rejected",
            "Routine health check ping",
            "General announcement: server maintenance tonight at 23:00",
            "Error: module disconnected",
            "Binding failed for device A015",
            "",
            "   ",
        ]
        for text in unrelated:
            msg = self._create_message(text)
            event = self.parser.parse_message(msg, authorized_channel_id=self.channel_id)
            self.assertIsNone(event, f"Should have ignored unrelated message: {text}")

    def test_reject_unauthorized_channel(self):
        """Messages from non-authorized channels must be dropped."""
        msg = self._create_message(
            "Binding Successful Device: A015",
            chat_id="-1009999999999"  # Unauthorized chat ID
        )
        event = self.parser.parse_message(msg, authorized_channel_id=self.channel_id)
        self.assertIsNone(event)

    def test_handle_malformed_messages(self):
        """Malformed, empty, None, or unexpected payloads must not raise exceptions."""
        malformed = [
            None,
            "",
            "{malformed json: true",
            "<div><b>Binding Successful</b></div>\x00\xff",
            "A" * 10000,  # extremely long message
        ]
        for val in malformed:
            msg = TelegramMessage(
                message_id=999,
                chat_id=int(self.channel_id),
                text=val or ""
            )
            # Should not crash
            event = self.parser.parse_message(msg, authorized_channel_id=self.channel_id)
            if not val or "Binding Successful" not in val:
                self.assertIsNone(event)

    def test_sms_keywords_and_tag_extraction(self):
        """Test SMS keyword detection and explicit SMS tag extraction."""
        parser = MessageParser()  # Uses updated DEFAULT_KEYWORDS
        msg1 = self._create_message("Auto SMS Sent: Device A015 [SMS 1]")
        ev1 = parser.parse_message(msg1, authorized_channel_id=self.channel_id)
        self.assertIsNotNone(ev1)
        self.assertEqual(ev1.device_id, "A015")
        self.assertEqual(ev1.sms_tag, "SMS 1")
        self.assertEqual(ev1.sms_count, 1)

        msg2 = self._create_message("SMS Sent for device DEV-99")
        ev2 = parser.parse_message(msg2, authorized_channel_id=self.channel_id)
        self.assertIsNotNone(ev2)
        self.assertEqual(ev2.device_id, "DEV-99")


if __name__ == "__main__":
    unittest.main()
