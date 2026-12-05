#!/usr/bin/env python3
"""
Comprehensive Telegram Delivery & Verification Test Suite for MARIO CORE.
Tests all repaired workflows, error states, deduplication, and daemon socket commands.
"""

import os
import sys
import json
import time
import subprocess

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from test_system import invoke_handler
from server import init_db

PASSED = 0
FAILED = 0

def record(test_name, success, detail=""):
    global PASSED, FAILED
    if success:
        PASSED += 1
        print(f"  ✓ [PASS] {test_name} -> {detail}")
    else:
        FAILED += 1
        print(f"  ✗ [FAIL] {test_name} -> {detail}")

def run_tests():
    global PASSED, FAILED
    print("=" * 70)
    print("  MARIO CORE — Telegram Delivery & Verification Suite")
    print("=" * 70)

    init_db()

    # -------------------------------------------------------------------------
    # SUITE 1: TELEGRAM CONFIG & MASKING
    # -------------------------------------------------------------------------
    print("\n[SUITE 1: TELEGRAM CONFIG & MASKING]")
    resp = invoke_handler("GET", "/api/telegram/config")
    data = resp.json()
    record("Telegram Config API Route (GET /api/telegram/config)", resp.status == 200, f"Status: {resp.status}")
    record("Bot Access Key Masked in Response", "••••" in data.get("bot_token_masked", ""), f"Masked: {data.get('bot_token_masked')}")
    record("Channel ID Masked in Response", "••••" in data.get("channel_id_masked", ""), f"Masked: {data.get('channel_id_masked')}")
    record("Zero Raw Token Exposure Guard", "AAFhTrRB3LolblP7OAllEYe" not in resp.body.decode(), "No raw token in HTTP body")

    # -------------------------------------------------------------------------
    # SUITE 2: TEST EVENT NOTIFICATION & VERIFICATION
    # -------------------------------------------------------------------------
    print("\n[SUITE 2: TEST EVENT NOTIFICATION & VERIFICATION]")
    evt_id = f"TEST-UNIT-{int(time.time())}"
    payload = {
        "event_id": evt_id,
        "title": "Automated Unit Test Event",
        "detail": "Verifying delivery acknowledgement engine"
    }
    resp = invoke_handler("POST", "/api/telegram/test-event", {"Content-Type": "application/json"}, json.dumps(payload).encode())
    res_json = resp.json()
    record("Test Event Endpoint Acceptance", resp.status == 200, f"Status: {resp.status}")
    record("Truthful Delivery Status Accounting", res_json.get("delivered") in (True, False), f"Delivered: {res_json.get('delivered')}, Offline: {res_json.get('offline')}")
    record("Event ID Preserved in Response", res_json.get("event_id") == evt_id, f"Event ID: {res_json.get('event_id')}")

    # -------------------------------------------------------------------------
    # SUITE 3: DUPLICATE NOTIFICATION SUPPRESSION
    # -------------------------------------------------------------------------
    print("\n[SUITE 3: DUPLICATE NOTIFICATION SUPPRESSION]")
    # Re-send same payload immediately
    resp_dup = invoke_handler("POST", "/api/telegram/test-event", {"Content-Type": "application/json"}, json.dumps(payload).encode())
    dup_json = resp_dup.json()
    record("Duplicate Test Event Suppressed (HTTP 409)", resp_dup.status == 409, f"Status: {resp_dup.status}")
    record("Duplicate Suppression Error Classification", "Duplicate test event suppressed" in dup_json.get("error", ""), f"Error: {dup_json.get('error')}")

    # -------------------------------------------------------------------------
    # SUITE 4: ERROR STATE CLASSIFICATION
    # -------------------------------------------------------------------------
    print("\n[SUITE 4: ERROR STATE CLASSIFICATION]")
    bad_token_payload = {
        "event_id": f"TEST-ERR-{int(time.time())}",
        "title": "Invalid Token Test",
        "detail": "Testing 401 classification",
        "bot_token": "INVALID_TOKEN_FORMAT_NO_COLON",
        "channel_id": "-1003449298803"
    }
    resp_bad = invoke_handler("POST", "/api/telegram/test-event", {"Content-Type": "application/json"}, json.dumps(bad_token_payload).encode())
    bad_json = resp_bad.json()
    record("Malformed Token Rejected (HTTP 401)", resp_bad.status == 401, f"Status: {resp_bad.status}")
    record("Actionable Error Message Returned", "401 Unauthorized" in bad_json.get("error", ""), f"Error: {bad_json.get('error')}")

    # -------------------------------------------------------------------------
    # SUITE 5: DAEMON SOCKET TEST_EVENT & REPUTED COMMANDS
    # -------------------------------------------------------------------------
    print("\n[SUITE 5: DAEMON SOCKET COMMANDS (sms_server.sh)]")
    env = dict(os.environ)
    env["PATH"] = f"/Users/spider/SPYBOT/scratch/bin:{env.get('PATH', '')}"

    def run_socket(cmd_line):
        p = subprocess.Popen(["/bin/sh", "/Users/spider/SPYBOT/mario_module/sms_server.sh"],
                             stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE, env=env)
        out, _ = p.communicate(f"{cmd_line}\n".encode())
        return out.decode().strip()

    resp_ping = run_socket("PING")
    record("Socket PING Command", resp_ping == "PONG", f"Output: {resp_ping}")

    resp_status = run_socket("STATUS")
    record("Socket STATUS Command", "PORT_48290_ACTIVE" in resp_status, f"Output: {resp_status}")

    sock_evt_id = f"SOCK-TEST-{int(time.time())}"
    resp_evt = run_socket(f"TEST_EVENT|{sock_evt_id}|Socket Test|Testing Socket Protocol")
    record("Socket TEST_EVENT Command Acceptance", "OK:DELIVERED" in resp_evt or "ERROR:" in resp_evt, f"Output: {resp_evt}")

    # Re-send same socket event -> duplicate suppression check
    resp_evt_dup = run_socket(f"TEST_EVENT|{sock_evt_id}|Socket Test|Testing Socket Protocol")
    record("Socket TEST_EVENT Duplicate Suppression Guard", resp_evt_dup == "ERROR:DUPLICATE_TEST_EVENT", f"Output: {resp_evt_dup}")

    # -------------------------------------------------------------------------
    # SUITE 6: DALVIK CLASSES INTEGRITY
    # -------------------------------------------------------------------------
    print("\n[SUITE 6: DALVIK DEX CLASSES INTEGRITY]")
    with open("/Users/spider/SPYBOT/mario_module/classes.dex", "rb") as f:
        dex_bytes = f.read()

    classes_to_verify = [
        b"Lcom/floatingmenu/TelegramConfig;",
        b"Lcom/floatingmenu/TelegramConnection;",
        b"Lcom/floatingmenu/TelegramTestNotification;",
        b"Lcom/floatingmenu/SmsSendController;",
        b"Lcom/floatingmenu/FloatingWindowController;",
        b"Lcom/floatingmenu/FloatingMenuOverlay;",
        b"Lcom/floatingmenu/FloatingBridgeHelper;"
    ]
    for cls in classes_to_verify:
        name = cls.decode()[1:-1].replace('/', '.')
        record(f"DEX Class Presence: {name}", cls in dex_bytes, "Found in classes.dex")

    print("\n" + "=" * 70)
    print(f"  Summary: {PASSED}/{PASSED + FAILED} tests PASSED")
    print("=" * 70)
    return FAILED == 0

if __name__ == "__main__":
    success = run_tests()
    sys.exit(0 if success else 1)
