#!/usr/bin/env python3
"""Mock Admin Panel Server for integration testing and verification.

Simulates the authenticated Admin Panel API endpoint described in Requirement 4.
"""

import json
import logging
import sys
from http.server import HTTPServer, BaseHTTPRequestHandler
from typing import Dict, Any

logging.basicConfig(level=logging.INFO, format="%(asctime)s [PANEL_SERVER] %(message)s")


class MockPanelHandler(BaseHTTPRequestHandler):
    """Handles incoming connection events from the Telegram Device Monitor."""

    EXPECTED_AUTH_TOKEN = "adm_sec_99a8b7c6d5e4f3a2b1c0"

    def do_POST(self):
        # 1. Endpoint routing
        if self.path not in ("/api/v1/devices/events", "/api/v1/devices/events/"):
            self.send_response(404)
            self.end_headers()
            self.wfile.write(b'{"error": "Endpoint not found"}')
            return

        # 2. Check Authorization Header
        auth_header = self.headers.get("Authorization", "")
        if not auth_header:
            logging.warning("Rejected request: Missing Authorization header")
            self.send_response(401)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(b'{"error": "Unauthorized: Missing Authorization header"}')
            return

        # Accept Bearer token or raw key
        token = auth_header.replace("Bearer ", "").replace("ApiKey ", "").strip()
        if token != self.EXPECTED_AUTH_TOKEN:
            logging.warning("Rejected request: Invalid token '%s'", token)
            self.send_response(403)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(b'{"error": "Forbidden: Invalid credentials"}')
            return

        # 3. Read Body
        content_length = int(self.headers.get("Content-Length", 0))
        post_data = self.rfile.read(content_length)

        try:
            payload: Dict[str, Any] = json.loads(post_data.decode("utf-8"))
        except json.JSONDecodeError:
            self.send_response(400)
            self.end_headers()
            self.wfile.write(b'{"error": "Invalid JSON"}')
            return

        # 4. Validate payload schema according to Requirement 4
        required_fields = ["event_type", "device_id", "status", "message", "timestamp", "event_id"]
        missing_fields = [f for f in required_fields if f not in payload]

        if missing_fields:
            logging.warning("Rejected payload: missing required fields %s", missing_fields)
            self.send_response(422)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            resp = json.dumps({"error": f"Missing fields: {missing_fields}"}).encode("utf-8")
            self.wfile.write(resp)
            return

        # 5. Success
        logging.info("=" * 60)
        logging.info("RECEIVED VALID CONNECTION EVENT AT ADMIN PANEL API:")
        logging.info("  Event ID   : %s", payload.get("event_id"))
        logging.info("  Device ID  : %s", payload.get("device_id"))
        logging.info("  Status     : %s", payload.get("status"))
        logging.info("  Message    : %s", payload.get("message"))
        logging.info("  Timestamp  : %s", payload.get("timestamp"))
        logging.info("  Event Type : %s", payload.get("event_type"))
        logging.info("=" * 60)

        response_body = json.dumps({
            "status": "SUCCESS",
            "message": "Connection event registered",
            "event_id": payload.get("event_id"),
            "device_id": payload.get("device_id")
        }).encode("utf-8")

        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(response_body)))
        self.end_headers()
        self.wfile.write(response_body)

    def log_message(self, format, *args):
        # Suppress default server access logs to keep terminal output clean
        pass


def run_mock_server(host: str = "127.0.0.1", port: int = 8080):
    server = HTTPServer((host, port), MockPanelHandler)
    logging.info("Mock Admin Panel API Server running at http://%s:%d/api/v1/devices/events", host, port)
    logging.info("Expected Authorization: Bearer %s", MockPanelHandler.EXPECTED_AUTH_TOKEN)
    logging.info("Press Ctrl+C to terminate.")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        logging.info("Shutting down Mock Admin Panel Server.")
        server.server_close()


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8080
    run_mock_server(port=port)
