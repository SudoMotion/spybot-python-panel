#!/usr/bin/env python3
"""Interactive Terminal Dummy Preview for Telegram Device Connection Status Monitor.

Demonstrates real-time message arrival, parsing, deduplication, notification,
and Admin Panel JSON delivery.
"""

import sys
import time
from datetime import datetime, timezone

# ANSI colors
CYAN = "\033[36m"
GREEN = "\033[32m"
YELLOW = "\033[33m"
RED = "\033[31m"
BOLD = "\033[1m"
RESET = "\033[0m"


def print_step(title):
    print(f"\n{BOLD}{CYAN}▶ {title}{RESET}")
    time.sleep(0.3)


def run_preview():
    print(f"\n{BOLD}{GREEN}{'=' * 75}{RESET}")
    print(f"{BOLD}{GREEN}   TELEGRAM DEVICE CONNECTION STATUS MONITOR - LIVE DUMMY PREVIEW{RESET}")
    print(f"{BOLD}{GREEN}{'=' * 75}{RESET}")

    # SCENARIO 1: Valid Device Connection Event
    print(f"\n{BOLD}{YELLOW}[SCENARIO 1: New Device Connection Event Detected]{RESET}")
    print_step("1. Telegram Channel Receives Post (@device_alerts_channel):")
    sample_text = (
        "⚡ [DEVICE ALERT]\n"
        "Binding Successful\n"
        "Device: A015\n"
        "Firmware: v2.4.1\n"
        "IP: 192.168.1.104"
    )
    print(f"{CYAN}┌────────────────────────────────────────────────────────┐{RESET}")
    for line in sample_text.splitlines():
        print(f"{CYAN}│  {line:<52} │{RESET}")
    print(f"{CYAN}└────────────────────────────────────────────────────────┘{RESET}")

    print_step("2. Monitor Ingestion & Regex Heuristics:")
    print(f"  • Source Chat ID   : {BOLD}-1001987654321{RESET} (Authorized Channel ✅)")
    print(f"  • Matched Keyword  : {BOLD}Binding Successful{RESET} ✅")
    print(f"  • Extracted Device : {BOLD}{GREEN}A015{RESET} ✅")
    print(f"  • Event ID Created : {BOLD}3f9a71b2-84c1-4b72-9ea0-6d30f81d9e2a{RESET}")

    print_step("3. Deduplication Engine Check:")
    print(f"  • Message Signature: -1001987654321:1001 -> Not in cache (First time seen ✅)")
    print(f"  • Device Window    : A015 -> No recent connections within 60s ✅")

    print_step("4. Standard Notification Rendered (Section 5 Format):")
    print("─" * 45)
    print(f"{BOLD}DEVICE CONNECTED SUCCESSFULLY{RESET}\n")
    print(f"Device: {BOLD}A015{RESET}")
    print(f"Status: {BOLD}{GREEN}CONNECTED{RESET}")
    print(f"Time: {datetime.now(timezone.utc).isoformat()}")
    print("─" * 45)

    print_step("5. Transmitting HTTPS POST to Authenticated Admin Panel API:")
    print(f"  POST https://panel.internal.example.com/api/v1/devices/events")
    print(f"  Authorization: Bearer adm_sec_99a8b7c6d5e4f3a2b1c0")
    print(f"  Content-Type: application/json")
    print(f"""  Payload:
  {{
    "event_type": "DEVICE_CONNECTION_SUCCESS",
    "device_id": "A015",
    "status": "CONNECTED",
    "message": "Device agent successfully connected",
    "timestamp": "{datetime.now(timezone.utc).isoformat()}",
    "event_id": "3f9a71b2-84c1-4b72-9ea0-6d30f81d9e2a"
  }}""")
    print(f"\n  {GREEN}✔ HTTP 200 OK Response Received from Panel:{RESET}")
    print(f'  {{"status": "SUCCESS", "event_id": "3f9a71b2-84c1-4b72-9ea0-6d30f81d9e2a", "code": 200}}')

    # SCENARIO 2: Duplicate Connection Flapping (Suppressed)
    print(f"\n\n{BOLD}{YELLOW}[SCENARIO 2: Device Reconnect Burst / Flapping within 60s]{RESET}")
    print_step("1. Telegram Channel Receives Immediate Flap from Device A015:")
    print(f"{CYAN}│  Agent Connection Successful for device A015.           │{RESET}")

    print_step("2. Deduplication Engine Check:")
    print(f"  • Device Signature : A015 -> {BOLD}{YELLOW}ALREADY CONNECTED 5s AGO{RESET}")
    print(f"  • Action           : {BOLD}{YELLOW}SUPPRESSED (55s remaining in sliding window){RESET}")
    print(f"  • Admin Panel API  : No redundant notification sent. Alert fatigue prevented ✅")

    # SCENARIO 3: Unrelated Message
    print(f"\n\n{BOLD}{YELLOW}[SCENARIO 3: Non-Connection Chat Message]{RESET}")
    print_step("1. Telegram Channel Receives General Message:")
    print(f"{CYAN}│  Notice: Server maintenance scheduled for 02:00 UTC.   │{RESET}")
    print_step("2. Keyword Filter Evaluation:")
    print(f"  • Check Result     : {BOLD}{RED}No success keywords matched{RESET}")
    print(f"  • Action           : {BOLD}SAFELY IGNORED (0 CPU / 0 Network overhead){RESET} ✅")

    print(f"\n{BOLD}{GREEN}{'=' * 75}{RESET}")
    print(f"{BOLD}{GREEN}   DUMMY PREVIEW COMPLETE - ALL SYSTEMS FUNCTIONING PERFECTLY{RESET}")
    print(f"{BOLD}{GREEN}{'=' * 75}{RESET}\n")


if __name__ == "__main__":
    run_preview()
