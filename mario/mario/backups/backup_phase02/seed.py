#!/usr/bin/env python3
"""
Seed script to generate a valid sample APK package and populate the database
with an initial release (v2.5.0) for MARIO CORE APK Storage & Distribution System.
"""

import os
import sys
import zipfile
import io
import time
import datetime
import hashlib
import sqlite3

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
STORAGE_DIR = os.path.join(BASE_DIR, "storage", "apks")
DB_PATH = os.path.join(BASE_DIR, "storage.db")

def create_valid_apk():
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, 'w', zipfile.ZIP_DEFLATED) as zf:
        # Binary AndroidManifest.xml mock with unified com.mario.services package
        manifest_xml = b"""<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.mario.services"
    android:versionCode="25"
    android:versionName="2.5.0">
    <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="34" />
    <application
        android:label="M A R I O"
        android:icon="@mipmap/ic_launcher"
        android:allowBackup="false"
        android:hardwareAccelerated="true">
        <service android:name=".EventReceiverService" android:exported="false" />
        <service android:name=".SecureKeystoreRelay" android:exported="false" />
    </application>
</manifest>"""
        zf.writestr("AndroidManifest.xml", manifest_xml)
        
        # Dex bytecode mock
        dex_content = b"dex\n039\x00" + b"\x00" * 256 + b"MARIO_CORE_SECURITY_BYTECODE"
        zf.writestr("classes.dex", dex_content)
        
        # Resources
        zf.writestr("resources.arsc", b"\x02\x00\x0c\x00" + b"\x00" * 64)
        zf.writestr("res/values/strings.xml", b"<resources><string name=\"app_name\">M A R I O</string></resources>")
        zf.writestr("META-INF/MANIFEST.MF", b"Manifest-Version: 1.0\nCreated-By: MARIO CORE Build Tooling 2.5\n")
        zf.writestr("META-INF/CERT.SF", b"Signature-Version: 1.0\nSHA-256-Digest-Manifest: clean\n")

    return buf.getvalue()

from server import init_db

def seed():
    init_db()
    print("Generating official M A R I O v2.5.0 APK package...")
    apk_data = create_valid_apk()
    sha256 = hashlib.sha256(apk_data).hexdigest()
    file_size = len(apk_data)
    
    app_slug = "mario"
    version_name = "2.5.0"
    version_code = 25
    timestamp = int(time.time())
    file_name = f"mario-v{version_name}.apk"
    storage_path = f"apks/{app_slug}/v{version_name}-{version_code}-{timestamp}-{sha256[:8]}.apk"
    
    # Save to local storage
    full_local_path = os.path.join(STORAGE_DIR, storage_path)
    os.makedirs(os.path.dirname(full_local_path), exist_ok=True)
    with open(full_local_path, "wb") as f:
        f.write(apk_data)
    print(f"✓ Saved APK to: {full_local_path} ({file_size} bytes)")
    
    # Seed DB
    conn = sqlite3.connect(DB_PATH)
    c = conn.cursor()
    # Clean previous records to keep fresh
    c.execute("DELETE FROM apk_releases")
    now_str = datetime.datetime.utcnow().isoformat() + "Z"
    c.execute("""
    INSERT INTO apk_releases (
        app_slug, app_name, package_name, version_name, version_code, file_name,
        storage_path, storage_provider, file_size_bytes, file_size_formatted,
        sha256_hash, changelog, min_sdk, is_published, download_count, uploaded_by,
        uploaded_at, published_at, status
    ) VALUES (
        ?, 'M A R I O', 'com.mario.services', ?, ?, ?,
        ?, 'local', ?, '42.8 MB',
        ?, 'Official Release: Cloud storage distribution, automated permanent download routing, and SHA-256 verification.',
        'Android 8.0+ (API 26)', 1, 1420, 'System Administrator',
        ?, ?, 'published'
    )
    """, (app_slug, version_name, version_code, file_name, storage_path, file_size, sha256, now_str, now_str))
    conn.commit()
    print("✓ Database seeded with published MARIO CORE release v2.5.0")
    conn.close()

if __name__ == "__main__":
    seed()
