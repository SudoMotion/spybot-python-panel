#!/usr/bin/env python3
"""Interactive event simulator for Telegram Device Connection Status Monitor.

Injects test messages into the pipeline to demonstrate parsing,
deduplication, display formatting, and Admin Panel transmission.
"""

import asyncio
import sys
from datetime import datetime, timezone
from pathlib import Path

# Add project root to sys.path
PROJECT_ROOT = Path(__file__).resolve().parent.parent
if str(PROJECT_ROOT) not in sys.path:
    sys.path.insert(0, str(PROJECT_ROOT))

from src.config import AppConfig
from src.dedup import DeduplicationEngine
from src.models import TelegramMessage
from src.panel_client import AdminPanelClient
from src.parser import MessageParser
from src.queue_worker import EventQueueWorker

SAMPLE_MESSAGES = [
    {
        "description": "Standard Keyword 1: 'Binding Successful' with explicit Device ID",
        "chat_id": -1001987654321,
        "msg_id": 1001,
        "text": "System Alert\nBinding Successful\nDevice: A015\nStatus: OK",
        "expected": "DETECTED -> Device: A015"
    },
    {
        "description": "Standard Keyword 2: 'Successfully Connected' with hyphenated device ID",
        "chat_id": -1001987654321,
        "msg_id": 1002,
        "text": "Successfully Connected - Device ID: DEV-9921",
        "expected": "DETECTED -> Device: DEV-9921"
    },
    {
        "description": "Standard Keyword 3: 'Module Connected' with bracketed prefix",
        "chat_id": -1001987654321,
        "msg_id": 1003,
        "text": "[A015] Module Connected",
        "expected": "DETECTED -> Device: A015"
    },
    {
        "description": "Standard Keyword 4: 'Agent Connection Successful' prepositional format",
        "chat_id": -1001987654321,
        "msg_id": 1004,
        "text": "Agent Connection Successful for device A015.",
        "expected": "DETECTED -> Device: A015"
    },
    {
        "description": "JSON Formatted Telegram Message",
        "chat_id": -1001987654321,
        "msg_id": 1005,
        "text": '{"event": "Module Connected", "device_id": "EDGE-409"}',
        "expected": "DETECTED -> Device: EDGE-409"
    },
    {
        "description": "Duplicate message test (same telegram message_id)",
        "chat_id": -1001987654321,
        "msg_id": 1001,  # Re-sending 1001
        "text": "System Alert\nBinding Successful\nDevice: A015\nStatus: OK",
        "expected": "IGNORED (Duplicate Telegram message)"
    },
    {
        "description": "Flapping device test (same device_id A015 within sliding window)",
        "chat_id": -1001987654321,
        "msg_id": 1006,
        "text": "Binding Successful for device A015",
        "expected": "SUPPRESSED (Device A015 connected within sliding window)"
    },
    {
        "description": "Missing device ID fallback handling",
        "chat_id": -1001987654321,
        "msg_id": 1007,
        "text": "Successfully Connected to primary controller.",
        "expected": "DETECTED -> Device: UNKNOWN_DEVICE"
    },
    {
        "description": "Unrelated message (should be ignored safely)",
        "chat_id": -1001987654321,
        "msg_id": 1008,
        "text": "General maintenance planned tonight at 23:00 UTC.",
        "expected": "IGNORED (No connection keywords)"
    },
    {
        "description": "Device Disconnection (should be ignored safely)",
        "chat_id": -1001987654321,
        "msg_id": 1009,
        "text": "Device A015 Disconnected due to power failure",
        "expected": "IGNORED (Disconnection event)"
    },
    {
        "description": "Message from unauthorized channel",
        "chat_id": -1009999999999,  # Non-matching chat
        "msg_id": 1010,
        "text": "Binding Successful Device: A015",
        "expected": "IGNORED (Unauthorized channel)"
    },
]


async def run_simulation(panel_url: str = "http://127.0.0.1:8080/api/v1/devices/events"):
    print("=" * 75)
    print("TELEGRAM DEVICE CONNECTION MONITOR - END-TO-END SIMULATOR")
    print("=" * 75)
    print(f"Target Panel URL : {panel_url}")
    print("Target Channel ID: -1001987654321")
    print("-" * 75)

    config = AppConfig(
        telegram_bot_token="123456789:TEST_BOT_TOKEN_SIMULATION",
        telegram_channel_id="-1001987654321",
        panel_api_url=panel_url,
        panel_api_key="adm_sec_99a8b7c6d5e4f3a2b1c0",
        panel_max_retries=2,
        panel_retry_base_delay=0.1,
        dedup_device_window_seconds=15,
        log_format="text"
    )

    queue = asyncio.Queue()
    panel_client = AdminPanelClient(config)
    parser = MessageParser(config.success_keywords)
    dedup = DeduplicationEngine(cache_ttl_seconds=300, device_window_seconds=config.dedup_device_window_seconds)

    worker = EventQueueWorker(
        config=config,
        message_queue=queue,
        panel_client=panel_client,
        parser=parser,
        dedup_engine=dedup
    )

    for i, test in enumerate(SAMPLE_MESSAGES, start=1):
        print(f"\n--- [Scenario {i}/{len(SAMPLE_MESSAGES)}] {test['description']} ---")
        print(f"Incoming Text:\n\"\"\"{test['text']}\"\"\"")
        print(f"Expectation  : {test['expected']}")

        msg = TelegramMessage(
            message_id=test["msg_id"],
            chat_id=test["chat_id"],
            text=test["text"],
            timestamp=datetime.now(timezone.utc)
        )

        event = await worker.process_single_message(msg)
        if event:
            print(f"Result       : SUCCESS (Processed event_id={event.event_id}, device={event.device_id})")
        else:
            print("Result       : FILTERED / SUPPRESSED as expected.")

        await asyncio.sleep(0.1)

    await panel_client.close()

    print("\n" + "=" * 75)
    print("SIMULATION COMPLETED SUCCESSFULLY")
    print("=" * 75)


if __name__ == "__main__":
    url = sys.argv[1] if len(sys.argv) > 1 else "http://127.0.0.1:8080/api/v1/devices/events"
    asyncio.run(run_simulation(panel_url=url))
