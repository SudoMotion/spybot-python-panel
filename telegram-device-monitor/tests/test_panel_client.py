"""Unit tests for AdminPanelClient: payload schema, auth headers, and retry handling."""

import asyncio
import json
import unittest
from typing import Dict, Any, Optional

from src.config import AppConfig
from src.http_client import AsyncHttpClient, HttpResponse
from src.models import ConnectionEvent
from src.panel_client import AdminPanelClient


class MockHttpClient(AsyncHttpClient):
    """Mock HTTP client that records calls and returns configurable responses."""

    def __init__(self, responses: Optional[list] = None):
        super().__init__()
        self.responses = list(responses or [])
        self.call_history = []

    async def post(
        self,
        url: str,
        json_data: Optional[Dict[str, Any]] = None,
        data: Optional[bytes] = None,
        headers: Optional[Dict[str, str]] = None,
        timeout: Optional[float] = None
    ) -> HttpResponse:
        self.call_history.append({
            "url": url,
            "json": json_data,
            "headers": headers,
            "timeout": timeout
        })
        if self.responses:
            status_code, body = self.responses.pop(0)
            return HttpResponse(status_code=status_code, content=body.encode("utf-8"))
        # Default 200 OK
        return HttpResponse(status_code=200, content=b'{"status":"ok"}')


class TestAdminPanelClient(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        self.config = AppConfig(
            telegram_bot_token="123456:ABC-DEF",
            telegram_channel_id="-100123",
            panel_api_url="https://panel.internal.example.com/api/v1/devices/events",
            panel_api_key="test_secret_key_123",
            panel_auth_scheme="Bearer",
            panel_auth_header_name="Authorization",
            panel_request_timeout=2.0,
            panel_max_retries=3,
            panel_retry_base_delay=0.01,  # Fast for tests
            panel_retry_max_delay=0.05
        )

    def _sample_event(self) -> ConnectionEvent:
        return ConnectionEvent(
            device_id="A015",
            event_type="DEVICE_CONNECTION_SUCCESS",
            status="CONNECTED",
            message="Device agent successfully connected",
            timestamp="2026-11-15T12:00:00.000000Z",
            event_id="test-uuid-456",
            source_channel="-100123"
        )

    async def test_exact_payload_structure(self):
        """Verify the JSON payload matches the specification in Section 4."""
        mock_http = MockHttpClient(responses=[(200, '{"result":"success"}')])
        client = AdminPanelClient(self.config, http_client=mock_http)

        event = self._sample_event()
        result = await client.send_connection_event(event)

        self.assertTrue(result.success)
        self.assertEqual(len(mock_http.call_history), 1)

        call = mock_http.call_history[0]
        payload = call["json"]
        self.assertEqual(payload["event_type"], "DEVICE_CONNECTION_SUCCESS")
        self.assertEqual(payload["device_id"], "A015")
        self.assertEqual(payload["status"], "CONNECTED")
        self.assertEqual(payload["message"], "Device agent successfully connected")
        self.assertEqual(payload["timestamp"], "2026-11-15T12:00:00.000000Z")
        self.assertEqual(payload["event_id"], "test-uuid-456")

        # Verify Auth header
        headers = call["headers"]
        self.assertIn("Authorization", headers)
        self.assertEqual(headers["Authorization"], "Bearer test_secret_key_123")
        self.assertEqual(headers["Content-Type"], "application/json")

    async def test_retry_on_server_500_error(self):
        """Ensure client retries on HTTP 500 up to max_retries."""
        # Fail twice with 500, then succeed on 3rd attempt
        responses = [
            (500, '{"error":"Internal Error"}'),
            (502, '{"error":"Bad Gateway"}'),
            (200, '{"status":"ok"}')
        ]
        mock_http = MockHttpClient(responses=responses)
        client = AdminPanelClient(self.config, http_client=mock_http)

        event = self._sample_event()
        result = await client.send_connection_event(event)

        self.assertTrue(result.success)
        self.assertEqual(result.attempts, 3)
        self.assertEqual(len(mock_http.call_history), 3)

    async def test_no_endless_retry_on_client_401(self):
        """Client errors (HTTP 401/403) should not be retried endlessly."""
        mock_http = MockHttpClient(responses=[(401, '{"error":"Unauthorized"}')])
        client = AdminPanelClient(self.config, http_client=mock_http)

        event = self._sample_event()
        result = await client.send_connection_event(event)

        self.assertFalse(result.success)
        self.assertEqual(result.attempts, 1)  # Aborted after first 401
        self.assertEqual(len(mock_http.call_history), 1)


if __name__ == "__main__":
    unittest.main()
