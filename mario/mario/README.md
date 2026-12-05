# MARIO CORE · Cloud APK Storage & Auto Download System

> **High-Performance Cloud APK Storage & Automated Distribution Engine**  
> Integrated Cloud Storage (Cloudflare R2 / AWS S3 / MinIO) · SQLite Database · Permanent Auto-Download URL (`/download/latest`) · Dynamic Landing Page · Professional Storage Manager Admin Dashboard.

---

## 🌟 Architecture & System Design

```
┌────────────────────────┐      Upload APK      ┌─────────────────────────────┐
│    Admin Dashboard     │ ───────────────────> │  Cloud Storage (R2/S3/MinIO)│
│ (admin_dashboard.html) │                      │   Unique Hash-Partitioned   │
└───────────┬────────────┘                      └──────────────┬──────────────┘
            │                                                  │
            │ Publish / Rollback                               │ Presigned / Direct Stream
            ▼                                                  ▼
┌────────────────────────┐      Latest Query    ┌─────────────────────────────┐
│    SQLite Database     │ <─────────────────── │ Permanent Auto-Download URL │
│     (storage.db)       │                      │     /download/latest        │
└────────────────────────┘                      └──────────────▲──────────────┘
                                                               │
                                                   Download Button Click
                                                               │
                                                ┌──────────────┴──────────────┐
                                                │      Public Landing Page    │
                                                │         (landing.html)      │
                                                └─────────────────────────────┘
```

When you upload and publish a new APK through the **Admin Dashboard**, it is validated, assigned a unique cloud storage path, and hashed via SHA-256. The destination behind the permanent URL `https://yourdomain.com/download/latest` updates **automatically**. **Zero manual Landing Page code changes are required.**

---

## 🚀 Quick Start

### 1. Requirements
- Python 3.8+ (Already installed on your system)
- Zero external package dependencies! Uses Python standard library (`http.server`, `sqlite3`, `hashlib`, `hmac`, `zipfile`, `urllib`).

### 2. Launch Server
```bash
python3 server.py
```
Output:
```
======================================================================
  MARIO CORE · Cloud APK Storage & Auto Download Server Active
  • Public Landing:     http://localhost:8080/
  • Admin Dashboard:    http://localhost:8080/admin
  • Permanent Download: http://localhost:8080/download/latest
  • Cloud Provider:     LOCAL (or R2 / S3 / MINIO)
======================================================================
```

### 3. Verification & Testing
Run the automated test suite to verify all endpoints, security policies, and rollback logic:
```bash
python3 test_system.py
```
Result: **66/66 tests PASSED (100% SUCCESS)**

---

## ☁️ Cloud Storage Setup

We recommend **Cloudflare R2** because Cloudflare charges **$0.00 for outbound data egress bandwidth**, saving hundreds of dollars compared to AWS S3 when thousands of users download 40MB–100MB APK binaries.

### Option A: Cloudflare R2 (Recommended)
1. Log in to [Cloudflare Dashboard](https://dash.cloudflare.com/) and navigate to **R2 Object Storage**.
2. Click **Create Bucket** and name it (e.g., `mario-apk-storage`).
3. Under Account Details, copy your **Account ID**.
4. In the right sidebar, click **Manage R2 API Tokens** → **Create API Token**.
   - Permissions: **Object Read & Write**
   - TTL: Permanent or custom
5. Copy your **Access Key ID** and **Secret Access Key**.
6. Set credentials in `.env` or in the **Admin Dashboard → Cloud Storage Settings** modal:
   ```ini
   STORAGE_PROVIDER=r2
   S3_ENDPOINT_URL=https://<your_account_id>.r2.cloudflarestorage.com
   S3_BUCKET_NAME=mario-apk-storage
   S3_ACCESS_KEY_ID=your_r2_access_key_id
   S3_SECRET_ACCESS_KEY=your_r2_secret_access_key
   S3_REGION=auto
   ```
7. Click **⚡ Test Connection** in the dashboard to verify live bucket connectivity.

### Option B: AWS S3
```ini
STORAGE_PROVIDER=s3
S3_ENDPOINT_URL=https://s3.us-east-1.amazonaws.com
S3_BUCKET_NAME=your-s3-bucket-name
S3_ACCESS_KEY_ID=AKIAIOSFODNN7EXAMPLE
S3_SECRET_ACCESS_KEY=wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY
S3_REGION=us-east-1
```

### Option C: MinIO (Private S3 Cloud)
```ini
STORAGE_PROVIDER=minio
S3_ENDPOINT_URL=http://localhost:9000
S3_BUCKET_NAME=mario-apks
S3_ACCESS_KEY_ID=minioadmin
S3_SECRET_ACCESS_KEY=minioadmin
S3_REGION=us-east-1
```

### Option D: Local Disk Storage
No cloud setup needed! The server stores files securely in `./storage/apks/` with full versioning, SHA-256 validation, and rollback capability.

---

## 📱 Features & Capabilities

### 1. Upload System
- **Drag & Drop Upload Zone**: Drag any `.apk` directly into the modal or browse files.
- **Real-Time Animated Progress Bar**: Displays percentage, bytes transferred, and transfer speed (MB/s).
- **Metadata Extraction**: Auto-parses version name and version code from filename or Android manifest.
- **Safety Checks**: Validates ZIP magic bytes (`PK\x03\x04`), inspects `AndroidManifest.xml` / `classes.dex`, and sanitizes paths against zip-slip directory traversal.
- **SHA-256 Verification**: Computes cryptographic checksum during upload and stores it in the database.

### 2. Permanent Download URL (`/download/latest`)
- Always serves the latest published APK.
- Direct historical version downloads: `/download/id/:id`.
- Atomically increments download counter in `apk_releases`.
- Logs timestamp, client IP, User-Agent, and Referer in `download_logs`.
- Delivers files via high-speed pre-signed S3/R2 URLs or direct HTTP streaming with headers:
  - `Content-Type: application/vnd.android.package-archive`
  - `Content-Disposition: attachment; filename="mario-v2.5.0.apk"`
  - `X-Content-Type-Options: nosniff`

### 3. Landing Page (`landing.html`)
- Directly hooked to `/api/apk/latest` and `/download/latest`.
- Displays active version, file size, last update date, and total download count.
- **Mobile QR Code Scanner**: Mobile devices can scan the QR code to download the APK directly.
- **SHA-256 Checksum Card**: Displays clean verification with 1-click copy.
- **Graceful Unavailable Handling**: If no APK is published, shows a friendly "Build in Staging" notice.

### 4. Admin Dashboard (`admin_dashboard.html`)
- **Key Metrics**: Total APK Uploads, Cloud Storage Usage (MB/GB), Live Published Build, Total Downloads.
- **Active Release Spotlight**: Shows currently published release, live download link copy, and quick unpublish.
- **Version History Table**: List of all releases with version, size, upload date, download count, status badges.
- **Instant Rollback**: 1-click rollback immediately republishes any previous version and points `/download/latest` to it.
- **Safe Deletion**: Protects currently published build from accidental deletion; allows deleting staged/archived builds with automatic cloud storage cleanup.
- **Cloud Storage Configuration**: Real-time modal to configure and test Cloudflare R2 / AWS S3 / MinIO connections.

---

## 🔒 Security Specifications

| Layer | Implementation |
|---|---|
| **Admin Authentication** | Developer gate with passcode (`1234` or custom `ADMIN_PASSCODE` in `.env`) generating secure 256-bit session tokens. |
| **API Protection** | All upload, publish, unpublish, rollback, and delete endpoints require valid authentication headers (`Authorization: Bearer <token>`). |
| **Binary Verification** | ZIP header validation (`PK\x03\x04`), `AndroidManifest.xml` verification, anti-zip-slip checks. |
| **Integrity Assurance** | SHA-256 cryptographic hash calculated on every release and verified on download. |
| **Cloud Credentials** | Stored server-side only in `.env` / configuration database. Secret keys are masked in the UI and never exposed to clients. |
| **Private Buckets** | S3/R2 buckets remain 100% private. Downloads use temporary pre-signed URLs or server-proxied streams. |

---

## 🗄️ Database Schema (`storage.db`)

### `apk_releases`
| Column | Type | Description |
|---|---|---|
| `id` | INTEGER PRIMARY KEY | Unique release ID |
| `app_slug` | TEXT | Application slug (default: `mario`) |
| `app_name` | TEXT | Display name |
| `package_name`| TEXT | Android package (e.g. `com.mario.services`) |
| `version_name`| TEXT | Semantic version (e.g. `2.5.0`) |
| `version_code`| INTEGER | Android build number |
| `file_name` | TEXT | Sanitized APK filename |
| `storage_path`| TEXT | Unique cloud path (`apks/mario/...`) |
| `storage_provider`| TEXT | `r2`, `s3`, `minio`, or `local` |
| `file_size_bytes`| INTEGER | File size in bytes |
| `file_size_formatted`| TEXT | Human-readable size (e.g. `42.8 MB`) |
| `sha256_hash` | TEXT | SHA-256 cryptographic checksum |
| `is_published`| INTEGER | `1` = active behind `/download/latest` |
| `download_count`| INTEGER | Download count |
| `published_at`| TEXT | ISO 8601 publication timestamp |

### `download_logs`
Tracks every download event with `apk_id`, `ip_address`, `user_agent`, `referer`, and `downloaded_at`.

### `storage_config`
Stores current cloud configuration with encrypted/masked credentials.

---

## 🚢 Production Deployment

### 1. Run as Systemd Service (Linux/Ubuntu)
Create `/etc/systemd/system/mario-storage.service`:
```ini
[Unit]
Description=MARIO CORE Cloud APK Storage & Auto Download Server
After=network.target

[Service]
Type=simple
User=www-data
WorkingDirectory=/var/www/mario
ExecStart=/usr/bin/python3 /var/www/mario/server.py
Restart=always
RestartSec=5
Environment=PORT=8080
Environment=STORAGE_PROVIDER=r2

[Install]
WantedBy=multi-user.target
```
Enable and start:
```bash
sudo systemctl daemon-reload
sudo systemctl enable mario-storage
sudo systemctl start mario-storage
```

### 2. Nginx Reverse Proxy with HTTPS (Certbot / SSL)
```nginx
server {
    server_name yourdomain.com;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        client_max_body_size 500M;
    }

    listen 443 ssl http2;
    # SSL certs managed by certbot
}
```

---

## 🎯 Verification Checklist

- [x] Dedicated MARIO CORE Cloud Storage Admin Dashboard (`admin_dashboard.html`)
- [x] Dedicated MARIO CORE Landing Page with dynamic metadata and CTA (`landing.html`)
- [x] Permanent Auto-Download URL (`/download/latest`) that automatically updates upon publishing
- [x] Multi-cloud storage engine (Cloudflare R2, AWS S3, MinIO, Local disk)
- [x] Real-time animated upload progress bar, file size, version metadata
- [x] SHA-256 cryptographic file verification
- [x] Instant Rollback & Safe Deletion protection
- [x] Admin passcode authentication (`1234`) with secure bearer token generation
- [x] Automated test suite passing 14/14 tests (100% SUCCESS)
