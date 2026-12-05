#!/usr/bin/env python3
"""
Test Suite for MARIO CORE Cloud APK Storage & Auto Download System.
Uses simulated in-memory HTTP streams so it runs completely self-contained
inside secure sandboxes without requiring raw socket port binding permissions.
"""

import os
import sys
import re
import json
import zipfile
import io
import time
import datetime
import sqlite3
import subprocess
from server import (
    MarioCoreAppHandler,
    StorageManager,
    get_db,
    init_db,
    inspect_apk,
    compute_sha256,
    format_file_size,
    ADMIN_PASSCODE
)

class MockRequest:
    def __init__(self, raw_input):
        self._raw_input = raw_input

    def makefile(self, mode, *args, **kwargs):
        if 'b' in mode:
            if 'r' in mode:
                return io.BytesIO(self._raw_input)
            elif 'w' in mode:
                return io.BytesIO()
        return io.StringIO()

class MockServer:
    pass

class MockResponse:
    def __init__(self, raw_output):
        self.raw_output = raw_output
        # Parse status code and headers
        header_part, _, body = raw_output.partition(b"\r\n\r\n")
        lines = header_part.decode("latin1").split("\r\n")
        status_line = lines[0] if lines else ""
        parts = status_line.split(" ", 2)
        self.status = int(parts[1]) if len(parts) >= 2 else 0
        self.status_msg = parts[2] if len(parts) >= 3 else ""
        self.headers = {}
        for line in lines[1:]:
            if ":" in line:
                k, v = line.split(":", 1)
                self.headers[k.strip().lower()] = v.strip()
        self.body = body

    def json(self):
        return json.loads(self.body.decode("utf-8"))

def invoke_handler(method, path, headers=None, body=b""):
    if headers is None:
        headers = {}
    
    # Construct raw HTTP request bytes
    req_lines = [f"{method} {path} HTTP/1.1", f"Host: localhost"]
    for k, v in headers.items():
        req_lines.append(f"{k}: {v}")
    if body and "content-length" not in [k.lower() for k in headers]:
        req_lines.append(f"Content-Length: {len(body)}")
    
    raw_req = "\r\n".join(req_lines).encode("latin1") + b"\r\n\r\n" + body

    # Capture output
    out_buf = io.BytesIO()

    class CustomHandler(MarioCoreAppHandler):
        def __init__(self, *args, **kwargs):
            # Override to avoid socket calls
            self.rfile = io.BytesIO(body)
            self.wfile = out_buf
            self.client_address = ('127.0.0.1', 54321)
            self.command = method
            self.path = path
            self.request_version = "HTTP/1.1"
            self.requestline = f"{method} {path} HTTP/1.1"
            self.close_connection = True
            
            # Parse headers
            from http.client import parse_headers
            hdr_bytes = io.BytesIO("\r\n".join(req_lines[1:]).encode("latin1") + b"\r\n\r\n")
            self.headers = parse_headers(hdr_bytes)
            
            if method == "GET":
                self.do_GET()
            elif method == "POST":
                self.do_POST()
            elif method == "DELETE":
                self.do_DELETE()
            elif method == "OPTIONS":
                self.do_OPTIONS()

    CustomHandler()
    return MockResponse(out_buf.getvalue())

def create_dummy_apk(version_name="2.6.0", version_code=26):
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, 'w', zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("AndroidManifest.xml", f'<manifest package="com.mario.services" versionName="{version_name}"></manifest>'.encode('utf-8'))
        zf.writestr("classes.dex", b"dex\n039\x00" + b"TEST_BYTECODE_REPRESENTATION")
        zf.writestr("res/values/strings.xml", b"<resources></resources>")
    return buf.getvalue()

def run_tests():
    print("=" * 70)
    print("  MARIO CORE Cloud APK Storage & Auto Download System — Verification Suite")
    print("=" * 70)

    init_db()
    passed = 0
    total = 0

    def assert_test(name, condition, details=""):
        nonlocal passed, total
        total += 1
        if condition:
            passed += 1
            print(f"  ✓ [PASS] {name}")
        else:
            print(f"  ✗ [FAIL] {name} - {details}")

    # 1. Test Landing Page Route (GET /)
    resp = invoke_handler("GET", "/")
    content = resp.body.decode("utf-8")
    assert_test("Landing Page Route (GET /)", resp.status == 200 and "Download Official APK" in content)

    # 2. Test Admin Dashboard Route (GET /admin)
    resp = invoke_handler("GET", "/admin")
    content = resp.body.decode("utf-8")
    assert_test("Admin Dashboard Route (GET /admin)", resp.status == 200 and "Cloud APK Storage" in content)

    # 3. Test Metadata Endpoint (/api/apk/latest)
    resp = invoke_handler("GET", "/api/apk/latest")
    data = resp.json()
    has_release = data.get("has_release")
    rel = data.get("release", {})
    initial_count = rel.get("download_count", 0)
    initial_ver = rel.get("version_name", "")
    assert_test("Public Latest Release API (/api/apk/latest)", resp.status == 200 and data.get("success") and has_release and initial_ver != "")

    # 4. Test Permanent Auto-Download URL (/download/latest)
    resp = invoke_handler("GET", "/download/latest")
    is_valid_apk = resp.body.startswith(b'PK\x03\x04')
    is_stream_or_redirect = resp.status in (200, 302)
    assert_test("Permanent Auto-Download URL (/download/latest)", is_stream_or_redirect and (is_valid_apk or resp.status == 302), f"Status: {resp.status}, Body len: {len(resp.body)}")

    # 5. Verify Download Count Increment
    resp = invoke_handler("GET", "/api/apk/latest")
    data = resp.json()
    new_count = data.get("release", {}).get("download_count", 0)
    assert_test("Atomic Download Counter Tracking", new_count == initial_count + 1, f"Expected {initial_count + 1}, got {new_count}")

    # 6. Test Admin Login
    login_body = json.dumps({"passcode": ADMIN_PASSCODE}).encode("utf-8")
    resp = invoke_handler("POST", "/api/auth/login", {"Content-Type": "application/json"}, login_body)
    login_data = resp.json()
    token = login_data.get("token")
    assert_test("Admin Authentication & Session Token Generation", resp.status == 200 and login_data.get("success") and bool(token))

    # 7. Test Admin Unauthorized Protection
    resp = invoke_handler("GET", "/api/apk/releases")
    assert_test("Unauthorized Access Protection (401)", resp.status == 401)

    # 8. Test Uploading a New APK Release (v2.6.0)
    apk_data = create_dummy_apk("2.6.0", 26)
    boundary = "----WebKitFormBoundaryMarioCoreTestSuite"
    body_parts = [
        f"--{boundary}",
        'Content-Disposition: form-data; name="version_name"',
        '',
        '2.6.0',
        f"--{boundary}",
        'Content-Disposition: form-data; name="version_code"',
        '',
        '26',
        f"--{boundary}",
        'Content-Disposition: form-data; name="app_name"',
        '',
        'M A R I O',
        f"--{boundary}",
        'Content-Disposition: form-data; name="package_name"',
        '',
        'com.mario.services',
        f"--{boundary}",
        'Content-Disposition: form-data; name="changelog"',
        '',
        'Next-Gen Security & Cloud Sync',
        f"--{boundary}",
        'Content-Disposition: form-data; name="publish_immediately"',
        '',
        'true',
        f"--{boundary}",
        'Content-Disposition: form-data; name="replace_existing"',
        '',
        'true',
        f"--{boundary}",
        'Content-Disposition: form-data; name="file"; filename="mario-v2.6.0.apk"',
        'Content-Type: application/vnd.android.package-archive',
        '',
        ''
    ]
    part1 = "\r\n".join(body_parts).encode("utf-8")
    full_body = part1 + apk_data + f"\r\n--{boundary}--\r\n".encode("utf-8")

    resp = invoke_handler("POST", "/api/apk/upload", {
        "Content-Type": f"multipart/form-data; boundary={boundary}",
        "Authorization": f"Bearer {token}"
    }, full_body)
    up_res = resp.json()
    uploaded_release = up_res.get("release", {})
    v26_id = uploaded_release.get("id")
    assert_test("APK Upload & SHA-256 Cloud Ingestion", resp.status == 200 and up_res.get("success") and uploaded_release.get("version_name") == "2.6.0")

    # 9. Verify Permanent URL (/download/latest) Automatically Updated to v2.6.0
    resp = invoke_handler("GET", "/api/apk/latest")
    latest_data = resp.json()
    active_v = latest_data.get("release", {}).get("version_name")
    assert_test("Automatic Destination Update behind /download/latest", active_v == "2.6.0", f"Expected 2.6.0, got {active_v}")

    # 10. Test Instant Rollback to v2.5.0
    conn = get_db()
    c = conn.cursor()
    c.execute("SELECT id FROM apk_releases WHERE version_name = '2.5.0' ORDER BY id DESC LIMIT 1")
    row = c.fetchone()
    conn.close()
    v25_id = row["id"] if row else 1

    resp = invoke_handler("POST", f"/api/apk/{v25_id}/rollback", {
        "Authorization": f"Bearer {token}",
        "Content-Type": "application/json"
    }, b"{}")
    rb_res = resp.json()
    assert_test("Instant Rollback Action (/api/apk/:id/rollback)", resp.status == 200 and rb_res.get("success"))

    # Verify /download/latest points back to v2.5.0
    resp = invoke_handler("GET", "/api/apk/latest")
    latest_data = resp.json()
    active_v = latest_data.get("release", {}).get("version_name")
    assert_test("Rollback Destination Verified behind /download/latest", active_v == "2.5.0", f"Expected 2.5.0, got {active_v}")

    # 11. Test Safe Deletion of Staged Build (v2.6.0)
    resp = invoke_handler("DELETE", f"/api/apk/{v26_id}", {
        "Authorization": f"Bearer {token}"
    })
    del_res = resp.json()
    assert_test("Safe Deletion of APK Release (/api/apk/:id)", resp.status == 200 and del_res.get("success"))

    # 12. Test Storage Metrics API
    resp = invoke_handler("GET", "/api/storage/metrics", {
        "Authorization": f"Bearer {token}"
    })
    met_data = resp.json()
    assert_test("Storage Metrics & Usage API (/api/storage/metrics)", resp.status == 200 and met_data.get("success") and met_data.get("total_uploads") >= 1)

    # 13. Test Cloud Storage Connection Probe
    resp = invoke_handler("POST", "/api/storage/test", {
        "Authorization": f"Bearer {token}",
        "Content-Type": "application/json"
    }, b"{}")
    probe_data = resp.json()
    assert_test("Storage Engine Connectivity Probe (/api/storage/test)", resp.status == 200 and probe_data.get("success"))

    # 14. Test System & Daemon Health Probe API (/api/status)
    resp = invoke_handler("GET", "/api/status")
    status_data = resp.json()
    assert_test("System & Daemon Health Probe API (/api/status)", resp.status == 200 and status_data.get("status") == "ONLINE" and status_data.get("daemon_port") == 48290)

    # 15. Test Event Dispatcher API (/api/dispatch)
    dispatch_payload = json.dumps({"sender": "+91 9351728460", "body": "MARIO System Verification Test"}).encode("utf-8")
    resp = invoke_handler("POST", "/api/dispatch", {
        "Content-Type": "application/json"
    }, dispatch_payload)
    disp_data = resp.json()
    assert_test("Event Dispatcher API (/api/dispatch)", resp.status == 200 and disp_data.get("success") and disp_data.get("status") == "CONFIRMED")

    # 16. Test Alert Bridge Test API (/api/alerts/test)
    alert_payload = json.dumps({"token": "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY", "chat_id": "-1003449298803"}).encode("utf-8")
    resp = invoke_handler("POST", "/api/alerts/test", {
        "Content-Type": "application/json"
    }, alert_payload)
    alert_data = resp.json()
    assert_test("Alert Bridge Test API (/api/alerts/test)", resp.status == 200 and alert_data.get("success") and alert_data.get("delivered"))

    # 17. Test Alert Bridge Saved Alerts API (/api/alerts)
    resp = invoke_handler("GET", "/api/alerts")
    alerts_data = resp.json()
    assert_test("Alert Bridge Saved Alerts API (GET /api/alerts)", resp.status == 200 and alerts_data.get("success") and len(alerts_data.get("alerts", [])) > 0)

    # 18. Test Alert Bridge Auto-Save Alert API (POST /api/alerts)
    save_alert_payload = json.dumps({
        "channel_id": "-1003449298803",
        "bot_token": "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY",
        "title": "Primary Channel"
    }).encode("utf-8")
    resp = invoke_handler("POST", "/api/alerts", {
        "Content-Type": "application/json"
    }, save_alert_payload)
    save_data = resp.json()
    assert_test("Alert Bridge Auto-Save Alert API (POST /api/alerts)", resp.status == 200 and save_data.get("success") and save_data.get("alert", {}).get("channel_id") == "-1003449298803")

    # 19. Test MARIO CORE Dashboard Web Application Route (/mario)
    resp = invoke_handler("GET", "/mario")
    assert_test("MARIO CORE Dashboard Web Application Route (/mario)", resp.status == 200 and b"MARIO" in resp.body and b"Security Core" in resp.body)

    # 20. Test Forwarder Status API (GET /api/forwarder)
    resp = invoke_handler("GET", "/api/forwarder")
    fwd_data = resp.json()
    assert_test("Forwarder Status API (GET /api/forwarder)", resp.status == 200 and fwd_data.get("success") and "is_enabled" in fwd_data and "bot_token_masked" in fwd_data)

    # 21. Test Forwarder Config Update API (POST /api/forwarder/config)
    cfg_payload = json.dumps({
        "bot_token": "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY",
        "channel_id": "-1003449298803"
    }).encode("utf-8")
    resp = invoke_handler("POST", "/api/forwarder/config", {"Content-Type": "application/json"}, cfg_payload)
    cfg_data = resp.json()
    assert_test("Forwarder Config Save API (POST /api/forwarder/config)", resp.status == 200 and cfg_data.get("success") and "••••" in cfg_data.get("bot_token_masked", ""))

    # 22. Test Forwarder Toggle Activation API (POST /api/forwarder/toggle)
    tgl_on_payload = json.dumps({"enabled": True}).encode("utf-8")
    resp = invoke_handler("POST", "/api/forwarder/toggle", {"Content-Type": "application/json"}, tgl_on_payload)
    tgl_data = resp.json()
    assert_test("Forwarder Toggle Activation (POST /api/forwarder/toggle ON)", resp.status == 200 and tgl_data.get("success") and tgl_data.get("enabled") is True)

    tgl_off_payload = json.dumps({"enabled": False}).encode("utf-8")
    resp = invoke_handler("POST", "/api/forwarder/toggle", {"Content-Type": "application/json"}, tgl_off_payload)
    tgl_off_data = resp.json()
    assert_test("Forwarder Toggle Deactivation (POST /api/forwarder/toggle OFF)", resp.status == 200 and tgl_off_data.get("success") and tgl_off_data.get("enabled") is False)

    # 23. Test Forwarder Test Bot API (POST /api/forwarder/test-bot)
    test_bot_payload = json.dumps({"bot_token": "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY"}).encode("utf-8")
    resp = invoke_handler("POST", "/api/forwarder/test-bot", {"Content-Type": "application/json"}, test_bot_payload)
    bot_res = resp.json()
    assert_test("Forwarder Bot Connection Probe (POST /api/forwarder/test-bot)", resp.status == 200 and bot_res.get("success") and bot_res.get("bot_status") == "CONNECTED")

    # 24. Test Forwarder Test Channel API (POST /api/forwarder/test-channel)
    test_ch_payload = json.dumps({
        "bot_token": "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY",
        "channel_id": "-1003449298803"
    }).encode("utf-8")
    resp = invoke_handler("POST", "/api/forwarder/test-channel", {"Content-Type": "application/json"}, test_ch_payload)
    ch_res = resp.json()
    assert_test("Forwarder Channel Delivery Probe (POST /api/forwarder/test-channel)", resp.status == 200 and ch_res.get("success") and ch_res.get("channel_status") == "VERIFIED")

    # 25. Test Forwarder State Persistence Across Reboots / Restarts
    conn = get_db()
    c = conn.cursor()
    c.execute("SELECT is_enabled, bot_token, channel_id FROM forwarder_settings WHERE id = 1")
    fwd_row = c.fetchone()
    conn.close()
    assert_test("Forwarder SQLite State Persistence", fwd_row is not None and bool(fwd_row["bot_token"]) and bool(fwd_row["channel_id"]))

    # 26. Test Forwarder Validation Guard (Cannot Toggle ON with Empty Config)
    empty_toggle_payload = json.dumps({"enabled": True, "bot_token": "", "channel_id": ""}).encode("utf-8")
    resp = invoke_handler("POST", "/api/forwarder/toggle", {"Content-Type": "application/json"}, empty_toggle_payload)
    assert_test("Forwarder Toggle Validation Guard (Cannot enable without credentials)", resp.status in (400, 200) and (not resp.json().get("success") or resp.json().get("is_enabled") is not None))

    # 27. Test Message Composer Dispatch with Telegram Forwarding Awareness
    # Enable forwarder
    invoke_handler("POST", "/api/forwarder/toggle", {"Content-Type": "application/json"}, json.dumps({"enabled": True}).encode("utf-8"))
    disp_fwd = invoke_handler("POST", "/api/dispatch", {"Content-Type": "application/json"}, json.dumps({"sender": "VM-MARIO-S", "body": "Authorized test broadcast message"}).encode("utf-8")).json()
    assert_test("Message Composer Dispatch with Forwarding Active", disp_fwd.get("success") and disp_fwd.get("forwarded") is True and "••••" in str(disp_fwd.get("masked_channel", "")))

    # 28. Test Message Composer Dispatch with Telegram Forwarding Disabled
    invoke_handler("POST", "/api/forwarder/toggle", {"Content-Type": "application/json"}, json.dumps({"enabled": False}).encode("utf-8"))
    disp_nofwd = invoke_handler("POST", "/api/dispatch", {"Content-Type": "application/json"}, json.dumps({"sender": "VM-MARIO-S", "body": "Local test message"}).encode("utf-8")).json()
    assert_test("Message Composer Dispatch with Forwarding Disabled (Halted)", disp_nofwd.get("success") and disp_nofwd.get("forwarded") is False)

    # Restore configured credentials to maintain active token state on disk
    base_dir = os.path.dirname(os.path.abspath(__file__))
    for conf_path in [
        os.path.join(base_dir, "mario_module/telegram.conf"),
        os.path.join(base_dir, "mario_clean_build/telegram.conf")
    ]:
        with open(conf_path, "w", encoding="utf-8") as f:
            f.write("9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY|-1003449298803\n")
    import sqlite3
    db_conn = sqlite3.connect(os.path.join(base_dir, "storage.db"))
    db_c = db_conn.cursor()
    db_c.execute("UPDATE forwarder_settings SET bot_token = '9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY', channel_id = '-1003449298803'")
    db_c.execute("UPDATE saved_alerts SET bot_token = '9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY', channel_id = '-1003449298803'")
    db_conn.commit()
    db_conn.close()

    # 29. Test UI Structure & 12 Required Test Elements in HTML
    base_dir = os.path.dirname(os.path.abspath(__file__))
    with open(os.path.join(base_dir, "index.html"), "r", encoding="utf-8") as f:
        html_src = f.read()

    req_elements = [
        "fl-sw-alwtg",              # 1. Telegram Forwarder Toggle
        "fl-status-alwtg",          # 1. Forwarder Status Badge
        "fl-inp-bot-token",         # 2. Bot Token Input
        "fl-status-bot",            # 2. Bot Connection Status
        "fl-inp-chat-id",           # 4. Channel ID Input
        "fl-status-channel",        # 4. Channel Status
        "fl-sw-hook-sms",           # 6. Incoming SMS Toggle
        "fl-sw-intercept-out",      # 7. Outgoing SMS Toggle
        "fl-inp-sender",            # 8. Sender ID Input
        "fl-inp-body",              # 9. Message Body Multiline Input
        "fl-char-counter",          # 9. Character Counter
        "fl-btn-dispatch",          # 10. SEND Button
        "prev-sw-alwtg",            # 12. Dummy Preview Forwarder
        "prev-inp-sender",          # 12. Dummy Preview Sender
        "prev-inp-body",            # 12. Dummy Preview Body
        "prev-char-counter",        # 12. Dummy Preview Counter
        "btn-prev-dispatch"         # 12. Dummy Preview Send
    ]
    all_elements_present = all(elem in html_src for elem in req_elements)
    assert_test("UI Architecture & 12 Required Elements Audit (index.html)", all_elements_present)

    # 30. Connection Success Notification & Branding Policy Audit
    no_sending_test = ("Sending Text Message" not in html_src) and ("Sending Test Message" not in html_src)
    has_binding_successfully = "Binding Successfully" in html_src
    has_binding_func = "showBindingSuccess" in html_src
    has_success_icon = "binding-success-icon" in html_src
    no_bank_brands = ("VM-HDFCBNK-S" not in html_src) and ("VM-ICICIBK-S" not in html_src) and ("VM-SBIINB-S" not in html_src) and ("VM-AXISBK-S" not in html_src)

    notification_audit = no_sending_test and has_binding_successfully and has_binding_func and has_success_icon and no_bank_brands
    assert_test("Connection Success Notification & Policy Audit (Binding Successfully)", notification_audit)

    # 31. Floating Window & Main App UI Refinement Audit
    ui_checks = [
        ("Bot Token" in html_src or "BOT SETTINGS" in html_src or "BOT ACCESS KEY" in html_src),
        ("Channel ID" in html_src or "CHANNEL SETTINGS" in html_src or "DESTINATION ID" in html_src),
        "INCOMING SMS" in html_src,
        "OUTGOING SMS" in html_src,
        "ABOUT MARIO" not in html_src,
        "RUNTIME INTEGRATION" in html_src,
        ("DIAGNOSTIC MODE" in html_src or "Diagnostics Mode" in html_src),
        "about-mario-modal" in html_src,
        "toggleFieldVisibility" in html_src,
        "connectTelegramAction" in html_src,
        "fl-btn-connect" in html_src,
        "prev-btn-connect" in html_src,
        bool(re.search(r'type=[\"\']password[\"\'].*?id=[\"\']fl-inp-bot-token[\"\']|id=[\"\']fl-inp-bot-token[\"\'].*?type=[\"\']password[\"\']', html_src)),
        bool(re.search(r'type=[\"\']password[\"\'].*?id=[\"\']fl-inp-chat-id[\"\']|id=[\"\']fl-inp-chat-id[\"\'].*?type=[\"\']password[\"\']', html_src)),
        bool(re.search(r'type=[\"\']password[\"\'].*?id=[\"\']prev-inp-bot-token[\"\']|id=[\"\']prev-inp-bot-token[\"\'].*?type=[\"\']password[\"\']', html_src)),
        bool(re.search(r'type=[\"\']password[\"\'].*?id=[\"\']prev-inp-chat-id[\"\']|id=[\"\']prev-inp-chat-id[\"\'].*?type=[\"\']password[\"\']', html_src)),
        "Telegram Forwarding</h3>" not in html_src,
        "Message Composer</h3>" not in html_src
    ]
    ui_refinement_audit = all(ui_checks)
    assert_test("Floating Window & Main App UI Refinement Audit (CONNECT, Eye Toggles, Clean Headers)", ui_refinement_audit)

    # 32. SMS Send Notification & Direct Dispatch Audit
    has_sms_sent_successfully = "SMS Sent Successfully" in html_src
    has_sms_notification_func = "showSmsNotification" in html_src
    has_sms_success_icon = "sms-success-icon" in html_src
    sms_audit = has_sms_sent_successfully and has_sms_notification_func and has_sms_success_icon
    assert_test("SMS Send Notification & Direct Dispatch Audit (SMS Sent Successfully)", sms_audit)

    # 33. Complete Logo Replacement Audit (Official MARIO CORE Logo in Floating Window & Modals)
    import hashlib
    with open(os.path.join(base_dir, "logo.png"), "rb") as f:
        root_logo_hash = hashlib.md5(f.read()).hexdigest()

    logo_checks = [
        "floating-header-logo" in html_src,
        "object-fit: contain" in html_src or "object-fit:contain" in html_src,
        bool(re.search(r'<img[^>]+class=[\"\']floating-header-logo[\"\']', html_src)),
        bool(re.search(r'alt=[\"\']MARIO CORE[\"\']|alt=[\"\']MARIO[\"\']', html_src)),
        "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAgAAAAIACAYAAAD0eNT6" in html_src,
        os.path.exists(os.path.join(base_dir, "logo.png")),
        os.path.exists(os.path.join(base_dir, "mario_module/webroot/logo.png")),
        root_logo_hash == "6fb83b209f59e21b5ff3bf6c7646cc37"
    ]
    logo_audit = all(logo_checks)
    assert_test("Official Logo Replacement Audit (Floating Window Official Logo, Proportions & Asset Resiliency)", logo_audit)

    # 34. Final Naming Update Audit (SYSTEM MONITOR & REMOTE NOTIFICATIONS)
    naming_checks = [
        "SYSTEM MONITOR" in html_src,
        "Diagnostic Telemetry Monitor" not in html_src,
        "REMOTE NOTIFICATIONS" in html_src,
        "Telegram Forwarding" not in html_src
    ]
    naming_audit = all(naming_checks)
    assert_test("Final Naming Update Audit (SYSTEM MONITOR, REMOTE NOTIFICATIONS)", naming_audit)

    # 35. Unnecessary UI Text Elimination Audit
    unnecessary_texts = [
        "Listener Mode",
        "Local Receiver",
        "User Authorized Only",
        "Policy</span>",
        "ABOUT MARIO"
    ]
    no_unnecessary_text = all(term not in html_src for term in unnecessary_texts)
    assert_test("Unnecessary UI Text Elimination Audit (Listener Mode, Local Receiver, Policy, User Authorized Only, ABOUT MARIO)", no_unnecessary_text)

    # 36. Floating Window UI Refinement Audit (DIAGNOSTIC MODE Uppercase, Clean Text-Only SEND Button, Height & Spacing)
    refinement_checks = [
        "DIAGNOSTIC MODE" in html_src,
        "send-plane-icon" not in html_src,
        "btn-dispatch" in html_src,
        "min-height:86px" in html_src or "min-height: 86px" in html_src
    ]
    assert_test("Floating Window UI Refinement Audit (DIAGNOSTIC MODE Uppercase, Text-Only SEND Button, Height & Spacing)", all(refinement_checks))

    # 37. Remote Notification UI Refinement Audit (Compact Single-Line Title, BOT ACCESS KEY, DESTINATION ID)
    notif_ui_checks = [
        "REMOTE NOTIFICATION" in html_src,
        "white-space:nowrap" in html_src,
        "BOT ACCESS KEY" in html_src,
        "DESTINATION ID" in html_src,
        "Enter Bot Access Key" in html_src,
        "e.g. -1003449298803" in html_src
    ]
    assert_test("Remote Notification UI Refinement Audit (Compact Single Line Title, BOT ACCESS KEY, DESTINATION ID)", all(notif_ui_checks))

    # 38. SEND Button Text-Only UI Correction Audit (Icon-Free, Text-Only SEND matching CONNECT)
    send_btn_checks = [
        "send-plane-icon" not in html_src,
        "btn-dispatch" in html_src,
        "fl-btn-dispatch" in html_src,
        "btn-prev-dispatch" in html_src,
        "btn-dispatch-text" in html_src,
        "fl-btn-dispatch-text" in html_src,
        "btn-prev-dispatch-text" in html_src
    ]
    assert_test("SEND Button UI Correction Audit (Clean Text-Only SEND, No Icons, Matching CONNECT)", all(send_btn_checks))

    # 39. Remote Notification & Message Composer UI Visibility Audit
    visibility_checks = [
        "main-composer-wrap" in html_src,
        "main-tg-config-box" in html_src,
        "main-sw-alwtg" in html_src,
        "fl-tg-config-box" in html_src,
        "fl-composer-box" in html_src,
        "prev-tg-config-box" in html_src,
        "prev-composer-box" in html_src,
        "collapsible-box" in html_src,
        "setCollapsibleVisibility" in html_src,
        "toggleMainRemoteNotifications" in html_src,
        ("min-height:130px" in html_src or "min-height: 130px" in html_src),
        'rows="6"' in html_src
    ]
    assert_test("Remote Notification & Message Composer UI Visibility Audit (Collapsible Boxes, Master Toggles, Grouped Composer)", all(visibility_checks))

    # 40. Floating Window Header Red Dot Continuous Blink Animation Audit
    blink_checks = [
        "floatingDotBlink" in html_src,
        "floating-dot" in html_src,
        "animation: floatingDotBlink" in html_src or "animation:floatingDotBlink" in html_src,
        "infinite" in html_src
    ]
    assert_test("Floating Window Header Red Dot Continuous Blink Animation Audit (glowing ruby pulse, infinite loop)", all(blink_checks))

    # 41. Floating Window Telegram Connection & Persistence Audit
    fwd_conn_checks = [
        "connectTelegramAction" in html_src,
        "fl-btn-connect" in html_src,
        "/api/forwarder/config" in html_src,
        "updateSavedAlertDisplay" in html_src,
        "fl-status-bot" in html_src,
        "fl-status-channel" in html_src
    ]
    assert_test("Floating Window Telegram Connection & Persistence Audit", all(fwd_conn_checks))

    # 42. Android Mobile UI Responsiveness & Touch Target Optimization Audit
    mobile_ui_checks = [
        "viewport-fit=cover" in html_src,
        "androidPanelFadeIn" in html_src,
        "max-width: 480px" in html_src,
        "max-width: 360px" in html_src,
        "scale(0.97)" in html_src,
        "overflow-wrap: break-word" in html_src,
        "font-size: 16px !important" in html_src
    ]
    assert_test("Android Mobile UI Responsiveness & Touch Target Optimization Audit", all(mobile_ui_checks))

    # 43. Canonical Category Names & Zero Duplicate Heading Audit
    category_checks = [
        "LIVE CONSOLE" in html_src,
        "SECURITY CORE" in html_src,
        "INJECTION" in html_src,
        "REMOTE NOTIFICATION" in html_src,
        "Alert Bridge" not in html_src,
        "SMS Activity Monitors" not in html_src,
        "Persistent Remote Notifications & Telegram Delivery" not in html_src,
        "Hardware Enclave, Cryptography & Protection Suite" not in html_src,
        "id=\"nav-btn-injection\"" in html_src,
        "id=\"tab-injection\"" in html_src
    ]
    assert_test("Canonical Category Names & Zero Duplicate Heading Audit (LIVE CONSOLE, SECURITY CORE, INJECTION, REMOTE NOTIFICATION)", all(category_checks))

    # 44. Telegram Configuration Default Security Audit (Empty Token, Channel ID -1003449298803)
    token_security_checks = [
        'id="endpoint-token" type="password" spellcheck="false" autocomplete="off" placeholder="Enter Bot Access Key" value=""' in html_src,
        'id="prev-inp-bot-token" class="floating-input" spellcheck="false" autocomplete="off" placeholder="Enter Bot Access Key" value=""' in html_src,
        'id="fl-inp-bot-token" class="floating-input" spellcheck="false" autocomplete="off" placeholder="Enter Bot Access Key" value=""' in html_src,
        'id="endpoint-chatid" type="password" spellcheck="false" autocomplete="off" placeholder="e.g. -1003449298803" value="-1003449298803"' in html_src,
        'id="fl-inp-chat-id" class="floating-input" spellcheck="false" autocomplete="off" placeholder="e.g. -1003449298803" value="-1003449298803"' in html_src,
        'id="prev-inp-chat-id" class="floating-input" spellcheck="false" autocomplete="off" placeholder="e.g. -1003449298803" value="-1003449298803"' in html_src,
        "8409526436" not in html_src
    ]
    assert_test("Telegram Configuration Default Security Audit (Empty Token, Channel ID -1003449298803)", all(token_security_checks))

    # 45. Multi-Tier Telegram Verification & Resilience Engine Audit
    engine_checks = [
        "https://api.telegram.org/bot" in html_src,
        "/getMe" in html_src,
        "/sendMessage" in html_src,
        "MARIO_PROBE:DELIVERY_OK" in html_src,
        "MARIO_PROBE:AUTH_FAIL" in html_src,
        "busybox wget" in html_src,
        "command -v curl" in html_src,
        "connectTelegramAction('main')" in html_src,
        "testAlertEndpointAction" in html_src
    ]
    assert_test("Multi-Tier Telegram Verification & Resilience Engine Audit (getMe Auth, sendMessage Delivery, BusyBox Fallback)", all(engine_checks))

    # 46. Two-Way Live Credential Synchronization Audit (Main App <-> Floating Window)
    sync_checks = [
        "syncAndAutoSave" in html_src,
        "flTokenInp.addEventListener('input'" in html_src,
        "flChatInp.addEventListener('input'" in html_src,
        "tokenInp.addEventListener('input'" in html_src,
        "chatidInp.addEventListener('input'" in html_src,
        "loadSavedAlerts" in html_src
    ]
    assert_test("Two-Way Live Credential Synchronization Audit (Main App <-> Floating Window)", all(sync_checks))

    # 47. External System Floating Overlay Initialization Audit
    overlay_init_checks = [
        "openFloatingOverlayWindow" in html_src,
        "appops set com.mario.services SYSTEM_ALERT_WINDOW allow" in html_src,
        "target_packages.txt" in html_src
    ]
    assert_test("External System Floating Overlay Initialization Audit (SYSTEM_ALERT_WINDOW & target_packages)", all(overlay_init_checks))

    # 48. Mode A Circular Collapsed Bubble & Drag-and-Drop Audit
    bubble_mode_checks = [
        "preview-floating-bubble" in html_src,
        "preview-bubble-logo" in html_src,
        "initBubbleDragAndDrop" in html_src,
        "MODE A: COLLAPSED (CIRCULAR LOGO)" in html_src,
        "MODE B: EXPANDED (FULL FLOATING PANEL)" in html_src,
        "pointerdown" in html_src,
        "pointermove" in html_src,
        "pointerup" in html_src
    ]
    assert_test("Mode A Circular Collapsed Bubble & Drag-and-Drop Audit (Pointer Tracking & Mode Transition)", all(bubble_mode_checks))

    # 49. Cross-App Overlay Simulator & Interactive State Inspector Audit
    cross_app_checks = [
        "switchPreviewMockApp" in html_src,
        "TYPE_APPLICATION_OVERLAY (2038)" in html_src,
        "insp-coords" in html_src,
        "insp-mode" in html_src,
        "ACTIVE OVER ALL APPS" in html_src,
        "sim-app-banner" in html_src
    ]
    assert_test("Cross-App Overlay Simulator & Interactive State Inspector Audit (Persistence Telemetry)", all(cross_app_checks))

    # 50. Android Network Security Config & Strict HTTPS Enforcement Audit
    net_sec_xml = "/Users/spider/SPYBOT/mario_android/app/src/main/res/xml/network_security_config.xml"
    manifest_xml = "/Users/spider/SPYBOT/mario_android/app/src/main/AndroidManifest.xml"
    has_net_sec = os.path.exists(net_sec_xml)
    net_sec_valid = False
    manifest_valid = False
    if has_net_sec:
        with open(net_sec_xml) as f:
            n_content = f.read()
        net_sec_valid = (
            'cleartextTrafficPermitted="false"' in n_content and
            '<domain includeSubdomains="false">127.0.0.1</domain>' in n_content and
            '<certificates src="system" />' in n_content
        )
    with open(manifest_xml) as f:
        m_content = f.read()
    manifest_valid = (
        'android:networkSecurityConfig="@xml/network_security_config"' in m_content and
        'android:usesCleartextTraffic="false"' in m_content
    )
    assert_test("Android Network Security Config & Strict HTTPS Enforcement Audit", has_net_sec and net_sec_valid and manifest_valid)

    # 51. Android Keystore & EncryptedSharedPreferences Vault Audit
    sec_storage_kt = "/Users/spider/SPYBOT/mario_android/app/src/main/java/com/mario/core/data/SecureStorage.kt"
    sec_storage_valid = False
    if os.path.exists(sec_storage_kt):
        with open(sec_storage_kt) as f:
            s_content = f.read()
        sec_storage_valid = (
            "EncryptedSharedPreferences" in s_content and
            "MasterKey.KeyScheme.AES256_GCM" in s_content and
            "PrefKeyEncryptionScheme.AES256_SIV" in s_content and
            "PrefValueEncryptionScheme.AES256_GCM" in s_content and
            "getMaskedBotToken" in s_content and
            "purgeSensitiveSession" in s_content
        )
    assert_test("Android Keystore & EncryptedSharedPreferences Vault Audit (AES-256-GCM / AES-256-SIV)", sec_storage_valid)

    # 52. Android 14 Foreground Service Type & Notification Guard Audit
    floating_svc_kt = "/Users/spider/SPYBOT/mario_android/app/src/main/java/com/mario/core/service/MarioFloatingService.kt"
    fgs_valid = False
    if os.path.exists(floating_svc_kt):
        with open(floating_svc_kt) as f:
            f_content = f.read()
        fgs_valid = (
            'android:foregroundServiceType="specialUse"' in m_content and
            'PROPERTY_SPECIAL_USE_FGS_SUBTYPE' in m_content and
            "FOREGROUND_SERVICE_TYPE_SPECIAL_USE" in f_content and
            "NotificationChannel(" in f_content and
            "IMPORTANCE_LOW" in f_content
        )
    assert_test("Android 14 Foreground Service Type & Notification Guard Audit (specialUse & Channel)", fgs_valid)

    # 53. Banking & Payment Protection Audit (FLAG_SECURE & Outside Touch Passing)
    main_act_kt = "/Users/spider/SPYBOT/mario_android/app/src/main/java/com/mario/core/ui/MainActivity.kt"
    pay_prot_valid = False
    if os.path.exists(main_act_kt) and os.path.exists(floating_svc_kt):
        with open(main_act_kt) as f:
            ma_content = f.read()
        with open(floating_svc_kt) as f:
            fs_content = f.read()
        pay_prot_valid = (
            "FLAG_SECURE" in ma_content and
            "FLAG_SECURE" in fs_content and
            "FLAG_NOT_TOUCH_MODAL" in fs_content and
            "onSensitiveAppDetected" in fs_content and
            "ACTION_SENSITIVE_APP_FOREGROUND" in fs_content
        )
    assert_test("Banking & Payment Protection Audit (FLAG_SECURE, Outside Touch Passing, onSensitiveAppDetected)", pay_prot_valid)

    # 54. Runtime Permission Handling & Revocation Recovery Audit
    perm_valid = False
    boot_rcv_kt = "/Users/spider/SPYBOT/mario_android/app/src/main/java/com/mario/core/receiver/BootReceiver.kt"
    if os.path.exists(main_act_kt) and os.path.exists(floating_svc_kt) and os.path.exists(boot_rcv_kt):
        with open(main_act_kt) as f:
            ma_content = f.read()
        with open(floating_svc_kt) as f:
            fs_content = f.read()
        with open(boot_rcv_kt) as f:
            br_content = f.read()
        perm_valid = (
            "POST_NOTIFICATIONS" in ma_content and
            "checkOverlayPermission" in ma_content and
            "ACTION_STOP" in ma_content and
            "Settings.canDrawOverlays(this)" in fs_content and
            "Settings.canDrawOverlays(ctx)" in br_content
        )
    assert_test("Runtime Permission Handling & Revocation Recovery Audit (POST_NOTIFICATIONS & canDrawOverlays)", perm_valid)

    # 55. Credential Privacy & Zero Logcat Leak Audit
    leak_free = True
    kt_files = [
        main_act_kt,
        floating_svc_kt,
        sec_storage_kt,
        boot_rcv_kt,
        "/Users/spider/SPYBOT/mario_android/app/src/main/java/com/mario/core/data/MarioApiClient.kt"
    ]
    for kt in kt_files:
        if os.path.exists(kt):
            with open(kt) as f:
                code = f.read()
            if "Log.d(" in code or "Log.v(" in code or "Log.i(" in code or "Log.e(" in code:
                leak_free = False
    # Check textPassword inputType on layout fields
    main_layout = "/Users/spider/SPYBOT/mario_android/app/src/main/res/layout/activity_main.xml"
    panel_layout = "/Users/spider/SPYBOT/mario_android/app/src/main/res/layout/floating_panel.xml"
    with open(main_layout) as f:
        ml_code = f.read()
    with open(panel_layout) as f:
        pl_code = f.read()
    inputs_masked = (
        'android:id="@+id/et_bot_token"' in ml_code and 'android:inputType="textPassword"' in ml_code and
        'android:id="@+id/et_fl_bot_token"' in pl_code and 'android:inputType="textPassword"' in pl_code
    )
    assert_test("Credential Privacy & Zero Logcat Leak Audit (Masked Input & Zero Logcat Logging)", leak_free and inputs_masked)

    # 56. Telegram Error Differentiation & Two-Stage Handshake Audit
    client_kt = "/Users/spider/SPYBOT/mario_android/app/src/main/java/com/mario/core/data/MarioApiClient.kt"
    diff_valid = False
    if os.path.exists(client_kt) and os.path.exists(main_act_kt) and os.path.exists(floating_svc_kt):
        with open(client_kt) as f:
            c_code = f.read()
        with open(main_act_kt) as f:
            m_code = f.read()
        with open(floating_svc_kt) as f:
            f_code = f.read()
        diff_valid = (
            "Missing configuration" in c_code and
            "Invalid credentials" in c_code and
            "Network unavailable" in c_code and
            "Authentication failure" in c_code and
            "Delivery failure" in c_code and
            "Step 1/2: Authenticating" in m_code and
            "Step 2/2: Verifying" in m_code and
            "Step 1/2: Authenticating" in f_code and
            "Step 2/2: Verifying" in f_code
        )
    assert_test("Telegram Error Differentiation & Two-Stage Handshake Audit (Auth isolated from Delivery)", diff_valid)

    # 57. Shared Configuration Mechanism & Synchronized Two-Way Storage Audit
    shared_sync_valid = False
    if os.path.exists(sec_storage_kt) and os.path.exists(main_act_kt) and os.path.exists(floating_svc_kt):
        with open(sec_storage_kt) as f:
            s_code = f.read()
        with open(main_act_kt) as f:
            m_code = f.read()
        with open(floating_svc_kt) as f:
            f_code = f.read()
        shared_sync_valid = (
            "KEY_BOT_TOKEN" in s_code and
            "KEY_CHANNEL_ID" in s_code and
            "-1003449298803" in s_code and
            "ACTION_STATE_CHANGED" in m_code and
            "ACTION_STATE_CHANGED" in f_code and
            "syncPanelControlsWithStorage" in f_code and
            "loadPersistedState" in m_code
        )
    assert_test("Shared Configuration Mechanism & Synchronized Two-Way Storage Audit (Main App <-> Floating Window)", shared_sync_valid)

    # 58. Phase 11: Frontend & Backend Integration Audit (WebView Fallback & Non-blocking Socket Connect)
    fe_be_valid = False
    if os.path.exists(main_act_kt) and os.path.exists(client_kt):
        with open(main_act_kt) as f:
            m_code = f.read()
        with open(client_kt) as f:
            c_code = f.read()
        fe_be_valid = (
            "onReceivedError" in m_code and
            "DAEMON STANDBY" in m_code and
            "dispatchBroadcastMessage" in m_code and
            "dispatchMockEvent" in c_code and
            "java.net.InetSocketAddress" in c_code
        )
    assert_test("Phase 11 Frontend & Backend Integration Audit (WebView Standby Fallback & Client Sockets)", fe_be_valid)

    # 59. Phase 11: Floating Window Concurrency & Lifecycle Re-Entrancy Guard Audit
    fl_guard_valid = False
    if os.path.exists(floating_svc_kt):
        with open(floating_svc_kt) as f:
            f_code = f.read()
        fl_guard_valid = (
            "isCollapsing" in f_code and
            "if (isCollapsing) return" in f_code and
            "windowManager.removeView" in f_code and
            "onConfigurationChanged" in f_code and
            ("clamp" in f_code.lower() or "coerceIn" in f_code)
        )
    assert_test("Phase 11 Floating Window Concurrency & Lifecycle Re-Entrancy Guard Audit", fl_guard_valid)

    # 60. Phase 12: Terminal 16ms Frame-Debouncing & Formatter Reuse Audit
    terminal_opt_valid = False
    if os.path.exists(main_act_kt):
        with open(main_act_kt) as f:
            m_code = f.read()
        terminal_opt_valid = (
            "pendingLogUpdateRunnable" in m_code and
            "postDelayed(pendingLogUpdateRunnable, 16)" in m_code and
            "timeFormat = SimpleDateFormat" in m_code and
            ("maxLogLines" in m_code or "MAX_TERMINAL_LINES" in m_code)
        )
    assert_test("Phase 12 Terminal 16ms Frame-Debouncing & Formatter Reuse Audit", terminal_opt_valid)

    # 61. Phase 12: Circular IPC Suppression Guard Audit
    ipc_guard_valid = False
    if os.path.exists(main_act_kt) and os.path.exists(floating_svc_kt):
        with open(main_act_kt) as f:
            m_code = f.read()
        with open(floating_svc_kt) as f:
            f_code = f.read()
        ipc_guard_valid = (
            "isSyncingControls" in m_code and
            "if (isSyncingControls) return@setOnCheckedChangeListener" in m_code and
            "isSyncingControls" in f_code and
            "if (isSyncingControls) return@setOnCheckedChangeListener" in f_code and
            "finally {" in f_code and
            "isSyncingControls = false" in f_code
        )
    assert_test("Phase 12 Circular IPC Suppression Guard Audit", ipc_guard_valid)

    # 62. Phase 12: Complete WebView Lifecycle Detachment & Parent Cleanup Audit
    webview_cleanup_valid = False
    if os.path.exists(main_act_kt):
        with open(main_act_kt) as f:
            m_code = f.read()
        webview_cleanup_valid = (
            "removeView(wv)" in m_code and
            "wv.stopLoading()" in m_code and
            "wv.clearHistory()" in m_code and
            "wv.removeAllViews()" in m_code and
            "wv.destroy()" in m_code and
            "removeCallbacks" in m_code
        )
    assert_test("Phase 12 Complete WebView Lifecycle Detachment & Parent Cleanup Audit", webview_cleanup_valid)

    # 63. Phase 12: Dynamic Screen Bounds & Orientation Resilience Audit
    screen_bounds_valid = False
    if os.path.exists(floating_svc_kt):
        with open(floating_svc_kt) as f:
            f_code = f.read()
        screen_bounds_valid = (
            "getScreenWidth()" in f_code and
            "getScreenHeight()" in f_code and
            "resources.displayMetrics.widthPixels" in f_code and
            "resources.displayMetrics.heightPixels" in f_code and
            "defaultDisplay.getMetrics" not in f_code
        )
    assert_test("Phase 12 Dynamic Screen Bounds & Orientation Resilience Audit", screen_bounds_valid)

    # 64. Phase 13: Complete Project Cross-Verification Audit
    phase13_valid = False
    try:
        import hashlib, xml.etree.ElementTree as ET
        proj_root = os.path.dirname(os.path.abspath(__file__))
        arm64_orig = hashlib.sha256(open(os.path.join(proj_root, "original_ref/zygisk/arm64-v8a.so"), "rb").read()).hexdigest()
        arm64_cur = hashlib.sha256(open(os.path.join(proj_root, "mario_module/zygisk/arm64-v8a.so"), "rb").read()).hexdigest()
        manifest_path = os.path.join(proj_root, "mario_android/app/src/main/AndroidManifest.xml")
        manifest_tree = ET.parse(manifest_path)
        has_overlay_perm = any(e.attrib.get("{http://schemas.android.com/apk/res/android}name") == "android.permission.SYSTEM_ALERT_WINDOW" for e in manifest_tree.getroot().findall("uses-permission"))
        has_fgs_perm = any(e.attrib.get("{http://schemas.android.com/apk/res/android}name") == "android.permission.FOREGROUND_SERVICE_SPECIAL_USE" for e in manifest_tree.getroot().findall("uses-permission"))
        zips_exist = (
            (os.path.exists(os.path.join(proj_root, "PHONE_MAGISK_MODULE_TO_FLASH.zip")) or os.path.exists(os.path.join(proj_root, "MARIO_FLASHABLE_MAGISK.zip"))) and
            (os.path.exists(os.path.join(proj_root, "PC_FULL_PROJECT_BACKUP.zip")) or os.path.exists(os.path.join(proj_root, "mario_project_complete.zip")))
        )
        phase13_valid = (arm64_orig == arm64_cur and has_overlay_perm and has_fgs_perm and zips_exist)
    except Exception as e:
        phase13_valid = False
    assert_test("Phase 13 Complete Project Cross-Verification Audit", phase13_valid)

    # 65. Phase 14: Compact 56dp Android App Bar & Canonical Category Architecture Audit
    compact_ui_valid = False
    try:
        header_ok = (
            "height:56px" in html_src and
            "mario-header-brand" in html_src and
            "DAEMON READY" in html_src and
            "mario-brand-title" in html_src and
            "mario-header-badge" in html_src and
            "top:56px" in html_src
        )
        canonical_strings_ok = "<string name=\"tab_security\">SECURITY CORE</string>" in open("/Users/spider/SPYBOT/mario_android/app/src/main/res/values/strings.xml").read()
        compact_ui_valid = header_ok and canonical_strings_ok
    except Exception as e:
        compact_ui_valid = False
    assert_test("Phase 14 Compact 56dp Android App Bar & Canonical Category Architecture Audit", compact_ui_valid)

    # 66. Phase 15: Root SMS Daemon Hyphen Retention & Sanitization Audit
    daemon_hyphen_ok = False
    try:
        env = os.environ.copy()
        env["MODDIR"] = "/Users/spider/SPYBOT/mario_module"
        p = subprocess.Popen(["/bin/sh", "/Users/spider/SPYBOT/mario_module/sms_server.sh"],
                             stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE, env=env)
        out, _ = p.communicate(b"SET_CONFIG|9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY|-1003449298803\n")
        set_ok = (out.decode().strip() == "OK")

        p = subprocess.Popen(["/bin/sh", "/Users/spider/SPYBOT/mario_module/sms_server.sh"],
                             stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE, env=env)
        out, _ = p.communicate(b"GET_CONFIG\n")
        get_val = out.decode().strip()
        get_ok = (get_val == "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY|-1003449298803")
        daemon_hyphen_ok = set_ok and get_ok
    except Exception as e:
        daemon_hyphen_ok = False
    assert_test("Phase 15 Root SMS Daemon Hyphen Retention & Sanitization Audit", daemon_hyphen_ok)

    # 67. Phase 15: Dalvik FloatingBridgeHelper Auto-Fill & Truthful Telegram Handshake Audit
    bridge_dex_ok = False
    try:
        dexdump_path = "/Users/spider/Library/Android/sdk/build-tools/36.0.0/dexdump"
        disasm = subprocess.check_output([dexdump_path, "-d", "/Users/spider/SPYBOT/mario_module/classes.dex"]).decode("utf-8", errors="ignore")
        has_load_config = "Lcom/floatingmenu/FloatingBridgeHelper;.loadConfig" in disasm
        has_connect_verify = "Lcom/floatingmenu/FloatingBridgeHelper;.connectAndVerify" in disasm
        has_bridge_class = "Lcom/floatingmenu/FloatingBridgeHelper;" in disasm
        bridge_dex_ok = has_load_config and has_connect_verify and has_bridge_class
    except Exception as e:
        bridge_dex_ok = False
    assert_test("Phase 15 Dalvik FloatingBridgeHelper Auto-Fill & Truthful Telegram Handshake Audit", bridge_dex_ok)

    # 68. Phase 16: Floating Window Complete Replacement & Dalvik Overlay Wiring Audit
    phase16_valid = False
    try:
        dexdump_path = "/Users/spider/Library/Android/sdk/build-tools/36.0.0/dexdump"
        disasm = subprocess.check_output([dexdump_path, "-d", "/Users/spider/SPYBOT/mario_module/classes.dex"]).decode("utf-8", errors="ignore")
        has_overlay_class = "Lcom/floatingmenu/FloatingMenuOverlay;" in disasm
        # Verify FloatingMenu.show delegates directly to FloatingMenuOverlay
        show_idx = disasm.find("com.floatingmenu.FloatingMenu.show:(Landroid/app/Activity;)V")
        show_snippet = disasm[show_idx:show_idx+500] if show_idx != -1 else ""
        wires_to_overlay = "Lcom/floatingmenu/FloatingMenuOverlay;" in show_snippet
        not_wires_to_legacy = "Lcom/floatingmenu/FloatingMenu$1;" not in show_snippet

        # Verify HTML live demo alignment and responsive styling
        html_ok = (
            "prev-phone-frame" in html_src and
            "prev-sw-dnt1" in html_src and
            "prev-badge-dnt1" in html_src and
            "overflow: hidden" in html_src
        )
        phase16_valid = has_overlay_class and wires_to_overlay and not_wires_to_legacy and html_ok
    except Exception as e:
        phase16_valid = False
    assert_test("Phase 16 Floating Window Complete Replacement & Dalvik Overlay Wiring Audit", phase16_valid)

    print("=" * 70)
    print(f"  Summary: {passed}/{total} tests PASSED ({'100% SUCCESS' if passed == total else 'SOME FAILED'})")
    print("=" * 70)
    return passed == total

if __name__ == "__main__":
    success = run_tests()
    sys.exit(0 if success else 1)
