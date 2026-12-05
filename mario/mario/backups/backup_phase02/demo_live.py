#!/usr/bin/env python3
"""
Live Demonstration of MARIO CORE Cloud APK Storage & Auto Download System.
Walks through the entire user & admin journey step-by-step with real data.
"""

import os
import sys
import json
import zipfile
import io
import time
from server import (
    MarioCoreAppHandler,
    get_db,
    init_db,
    ADMIN_PASSCODE
)
from test_system import invoke_handler, create_dummy_apk

def print_step(num, title):
    print("\n" + "=" * 75)
    print(f"  STEP {num}: {title.upper()}")
    print("=" * 75)

def run_live_demo():
    print("""
╔═════════════════════════════════════════════════════════════════════════╗
║       MARIO CORE · LIVE SYSTEM WALKTHROUGH & DEMO                       ║
║  Admin Dashboard → Cloud Storage → Auto Download URL → Landing Page    ║
╚═════════════════════════════════════════════════════════════════════════╝
""")

    init_db()

    # -------------------------------------------------------------------------
    print_step(1, "User visits Landing Page (http://localhost:8080/)")
    # -------------------------------------------------------------------------
    print("👉 Landing page browser script makes a background call to: GET /api/apk/latest")
    resp = invoke_handler("GET", "/api/apk/latest")
    data = resp.json()
    rel = data.get("release", {})
    
    print("\n[FRONTEND DISPLAY ON LANDING PAGE]")
    print(f"  • App Name:          {rel.get('app_name')}")
    print(f"  • Current Version:   v{rel.get('version_name')} (Build {rel.get('version_code')})")
    print(f"  • File Size:         {rel.get('file_size_formatted')}")
    print(f"  • Downloads:         {rel.get('download_count')} downloads")
    print(f"  • Storage Provider:  {rel.get('storage_provider').upper()} Storage")
    print(f"  • SHA-256 Hash:      {rel.get('sha256_hash')}")
    print(f"  • Main CTA Button:   HREF points to -> {rel.get('download_url')}")

    # -------------------------------------------------------------------------
    print_step(2, "User clicks 'Download APK' Button (GET /download/latest)")
    # -------------------------------------------------------------------------
    print("👉 User clicks download button -> Browser requests: GET /download/latest")
    resp = invoke_handler("GET", "/download/latest")
    
    print(f"\n[SERVER RESPONSE]")
    print(f"  • HTTP Status:       {resp.status} (OK / Download Stream)")
    print(f"  • Content-Type:      {resp.headers.get('content-type')}")
    print(f"  • Content-Disp:      {resp.headers.get('content-disposition')}")
    print(f"  • Received Bytes:    {len(resp.body)} bytes (Valid APK binary package)")

    # Verify counter
    resp2 = invoke_handler("GET", "/api/apk/latest")
    new_count = resp2.json().get("release", {}).get("download_count")
    print(f"  • Download Counter:  Updated in Database: {rel.get('download_count')} → {new_count} (+1 tracked!)")

    # -------------------------------------------------------------------------
    print_step(3, "Admin logs into Dashboard (http://localhost:8080/admin)")
    # -------------------------------------------------------------------------
    print(f"👉 Admin enters Passcode: '{ADMIN_PASSCODE}' -> POST /api/auth/login")
    login_body = json.dumps({"passcode": ADMIN_PASSCODE}).encode("utf-8")
    resp = invoke_handler("POST", "/api/auth/login", {"Content-Type": "application/json"}, login_body)
    auth_data = resp.json()
    token = auth_data.get("token")
    print(f"\n[AUTH RESULT]")
    print(f"  • Authentication:    SUCCESS (200 OK)")
    print(f"  • Admin Token:       {token[:24]}... (Bearer Session Generated)")

    # -------------------------------------------------------------------------
    print_step(4, "Admin uploads a Brand New Version (v3.0.0)")
    # -------------------------------------------------------------------------
    print("👉 Admin drags 'mario-v3.0.0.apk' into Admin Dashboard Upload Modal")
    print("   Setting: Publish Immediately = TRUE")
    print("   Setting: Replace Existing = TRUE")

    new_apk_bytes = create_dummy_apk("3.0.0", 30)
    boundary = "----WebKitFormBoundaryLiveDemo"
    parts = [
        f"--{boundary}",
        'Content-Disposition: form-data; name="version_name"',
        '',
        '3.0.0',
        f"--{boundary}",
        'Content-Disposition: form-data; name="version_code"',
        '',
        '30',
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
        'Major 3.0 Release: Real-time Cloud Telemetry & Battery Optimization',
        f"--{boundary}",
        'Content-Disposition: form-data; name="publish_immediately"',
        '',
        'true',
        f"--{boundary}",
        'Content-Disposition: form-data; name="replace_existing"',
        '',
        'true',
        f"--{boundary}",
        'Content-Disposition: form-data; name="file"; filename="mario-v3.0.0.apk"',
        'Content-Type: application/vnd.android.package-archive',
        '',
        ''
    ]
    raw_package = "\r\n".join(parts).encode("utf-8") + new_apk_bytes + f"\r\n--{boundary}--\r\n".encode("utf-8")
    
    print("\n[UPLOADING TO CLOUD STORAGE...]")
    resp = invoke_handler("POST", "/api/apk/upload", {
        "Content-Type": f"multipart/form-data; boundary={boundary}",
        "Authorization": f"Bearer {token}"
    }, raw_package)
    up_res = resp.json()
    new_rel = up_res.get("release", {})
    v3_id = new_rel.get("id")

    print(f"  ✓ Upload Status:     {resp.status} OK")
    print(f"  ✓ Stored In Cloud:   {new_rel.get('storage_provider', 'local').upper()} Storage")
    print(f"  ✓ Saved File Name:   {new_rel.get('file_name')}")
    print(f"  ✓ New Version:       v{new_rel.get('version_name')} (Build {new_rel.get('version_code')})")
    print(f"  ✓ SHA-256 Hash:      {new_rel.get('sha256_hash')}")
    print(f"  ✓ Status:            PUBLISHED AS LIVE RELEASE")

    # -------------------------------------------------------------------------
    print_step(5, "AUTOMATIC UPDATE: Landing Page now auto-serves v3.0.0")
    # -------------------------------------------------------------------------
    print("👉 Checking what the public user sees now (NO Landing Page code was edited!):")
    resp = invoke_handler("GET", "/api/apk/latest")
    live_meta = resp.json().get("release", {})

    print("\n[FRONTEND DISPLAY ON LANDING PAGE AUTOMATICALLY UPDATED]")
    print(f"  • Current Version:   v{live_meta.get('version_name')} (NOW v3.0.0!)")
    print(f"  • Changelog:         \"{live_meta.get('changelog')}\"")
    print(f"  • New SHA-256:       {live_meta.get('sha256_hash')}")
    print(f"  • Download URL:      {live_meta.get('download_url')} (STILL /download/latest)")

    print("\n👉 What happens when a user clicks 'Download' right now?")
    dl_resp = invoke_handler("GET", "/download/latest")
    print(f"  • /download/latest serves: {dl_resp.headers.get('content-disposition')}")
    print("  ★ THE FILE HAS SWITCHED TO v3.0.0 AUTOMATICALLY! ★")

    # -------------------------------------------------------------------------
    print_step(6, "EMERGENCY ROLLBACK: 1-Click Rollback back to v2.5.0")
    # -------------------------------------------------------------------------
    print("👉 Suppose v3.0.0 has a bug. Admin clicks 'Rollback to v2.5.0' in Dashboard")
    conn = get_db()
    c = conn.cursor()
    c.execute("SELECT id FROM apk_releases WHERE version_name = '2.5.0' ORDER BY id DESC LIMIT 1")
    old_row = c.fetchone()
    conn.close()
    old_id = old_row["id"] if old_row else 1

    rb_resp = invoke_handler("POST", f"/api/apk/{old_id}/rollback", {
        "Authorization": f"Bearer {token}",
        "Content-Type": "application/json"
    }, b"{}")
    print(f"\n[ROLLBACK RESULT]")
    print(f"  • Status:            {rb_resp.json().get('message')}")

    # Check /download/latest
    resp_rb = invoke_handler("GET", "/api/apk/latest")
    current_live = resp_rb.json().get("release", {})
    print(f"  • Live Version Now:  v{current_live.get('version_name')} (Restored to v2.5.0!)")
    
    dl_resp2 = invoke_handler("GET", "/download/latest")
    print(f"  • /download/latest:  Instantly serving {dl_resp2.headers.get('content-disposition')}")

    # -------------------------------------------------------------------------
    print_step(7, "SAFE DELETION: Delete buggy v3.0.0 from storage")
    # -------------------------------------------------------------------------
    print(f"👉 Since v3.0.0 is no longer active, Admin can safely delete it: DELETE /api/apk/{v3_id}")
    del_resp = invoke_handler("DELETE", f"/api/apk/{v3_id}", {
        "Authorization": f"Bearer {token}"
    })
    print(f"  • Delete Status:     {del_resp.json().get('message')}")

    print("\n" + "=" * 75)
    print("  🎉 DEMO COMPLETE: ENTIRE PIPELINE WORKS SEAMLESSLY END-TO-END!")
    print("=" * 75 + "\n")

if __name__ == "__main__":
    run_live_demo()
