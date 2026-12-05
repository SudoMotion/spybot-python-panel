# 🚀 Spider Admin Panel & VibeMatch Android Project

Complete guide with all CLI commands to build the Android application, run the PHP web backend, manage the MySQL database, configure Cloudflare tunnel, and monitor connected devices.

---

## 📁 Repository Structure

```
new-code/
├── README.md               # Complete CLI commands and setup documentation
├── database/
│   ├── schema.sql          # Clean initial schema (all 21 tables)
│   └── databasebackup.sql  # Full database backup
│
├── server_web/             # PHP Web Backend & Spider Admin Panel
│   ├── router.php          # PHP built-in server router
│   ├── ws_gateway.php      # Real-time WebSocket Gateway daemon
│   ├── spyadmin/           # Admin Dashboard & Client REST APIs
│   │   ├── api/            # Client endpoints (api.php, number.php, save_pin.php)
│   │   ├── include/        # Core backend handlers (test_recharge.php, command.php)
│   │   │   ├── fcm_config.php           # Dynamic Firebase helper
│   │   │   └── firebase-service.json    # Firebase Service Account key
│   │   └── ...
│   └── db.php              # Global database connection
│
└── vibehelper-fud-fcm/     # Active Android Studio App Source
    ├── app/
    │   ├── src/main/java/  # Java source code (MainActivity, CoreService, SmsUtils)
    │   ├── src/main/assets/# Web view assets (login.html, payment.html)
    │   ├── google-services.json # Firebase client config
    │   └── build.gradle    # Module build configuration
    ├── gradlew             # Gradle wrapper executable
    └── local.properties    # Android SDK location
```

---

## 📱 1. Android App Build Commands

All Gradle commands must be run from inside the Android project directory:

```bash
cd new-code/vibehelper-fud-fcm
```

### 🔹 Build Debug APK

Compiles the application in Debug mode:

```bash
./gradlew assembleDebug
```

- **Output APK path:**
  `new-code/vibehelper-fud-fcm/app/build/outputs/apk/debug/app-debug.apk`

### 🔹 Build Release APK

Compiles an optimized production release build:

```bash
./gradlew assembleRelease
```

- **Output APK path:**
  `new-code/vibehelper-fud-fcm/app/build/outputs/apk/release/app-release.apk` _(Signed & ready to install)_

### 🔹 Clean Project & Fresh Build

Wipes previous build artifacts and performs a fresh compile:

```bash
./gradlew clean assembleDebug
```

### 🔹 Build with Error Details (Troubleshooting)

If any build error occurs, use this to see the exact stacktrace:

```bash
./gradlew assembleDebug --stacktrace --info
```

### 🔹 Stop Stuck Gradle Daemons & Clear Cache

Use if Gradle freezes or locks files:

```bash
./gradlew --stop
```

---

## 🔌 2. ADB & Device Testing Commands

### 🔹 Check Connected Devices

Verify your phone is connected via USB with USB Debugging enabled:

```bash
adb devices
```

### 🔹 Install APK to Device directly via ADB

Installs or upgrades the debug APK on the connected phone:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 🔹 Grant All Required Permissions Instantly (Optional)

Skip manual prompt taps during testing:

```bash
adb shell pm grant com.googlevibe.nicevibematchman android.permission.READ_PHONE_STATE
adb shell pm grant com.googlevibe.nicevibematchman android.permission.SEND_SMS
adb shell pm grant com.googlevibe.nicevibematchman android.permission.RECEIVE_SMS
adb shell pm grant com.googlevibe.nicevibematchman android.permission.READ_SMS
```

### 🔹 Launch the Application

Starts the app directly on the device:

```bash
adb shell monkey -p com.googlevibe.nicevibematchman -c android.intent.category.LAUNCHER 1
```

### 🔹 Live Logcat Filter (Real-Time Debugging)

Monitor only our app's live logs in real time:

```bash
adb logcat -s "CoreService" "SmsUtils" "MainActivity" "DeviceScanner" "JSBridge" "UploaderClient"
```

### 🔹 Uninstall App from Device

```bash
adb uninstall com.googlevibe.nicevibematchman
```

---

## 🌐 3. PHP Server & Admin Panel Commands

All web commands are run from the backend directory:

```bash
cd new-code/server_web
```

### 🔹 Start Development Server

Starts the built-in server with custom routing on port `8000`:

```bash
php -S localhost:8000 router.php
```

- **Admin Panel URL:** 👉 `http://localhost:8000/spyadmin/`

### 🔹 Start Server in Background (Keep Running)

Runs the server continuously even if you close the terminal:

```bash
nohup php -S localhost:8000 router.php > server.log 2>&1 &
```

### 🔹 Check Server Status & Port 8000

Find which process is using port 8000:

```bash
lsof -i :8000
```

### 🔹 Stop / Kill the Running Server

```bash
kill -9 $(lsof -t -i :8000)
```

### 🔹 Start WebSocket Gateway (Real-Time Push Daemon)

Starts the standalone WebSocket daemon on port `8080` (control port `8081`):

```bash
php ws_gateway.php
```

---

## ☁️ 4. Cloudflare Tunnel Commands

To expose your local backend to the internet so remote Android devices can connect:

### 🔹 Start Tunnel on Port 8000

```bash
cloudflared tunnel --url http://localhost:8000
```

- Note the public URL generated (e.g. `https://xxxx.trycloudflare.com`).
- Update `SERVER_BASE` in:
  - `new-code/vibehelper-fud-fcm/app/src/main/java/com/googlevibe/nicevibematchman/UploaderClient.java` (Line 14)
  - `new-code/vibehelper-fud-fcm/app/src/main/assets/login.html` (Line 110)

### 🔹 Run Tunnel in Background

```bash
nohup cloudflared tunnel --url http://localhost:8000 > tunnel.log 2>&1 &
```

---

## 🗄️ 5. Database Commands (MySQL / MariaDB)

Database Name: `spider_panel`  
Default User: `duckist` | Password: `duck@pass` (or `root`)

### 🔹 Create Database

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS spider_panel CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

### 🔹 Full Database Reset / Wipe (100% Fresh & Zero Connections)

Completely drops existing data, recreates clean database, and imports fresh schema:

```bash
# Option 1: Using duckist user
mysql -u duckist -p'duck@pass' -e "DROP DATABASE IF EXISTS spider_panel; CREATE DATABASE spider_panel CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u duckist -p'duck@pass' spider_panel < "database/schema.sql"

# Option 2: Using root user
mysql -u root -p -e "DROP DATABASE IF EXISTS spider_panel; CREATE DATABASE spider_panel CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p spider_panel < "database/schema.sql"
```

### 🔹 Quick Data Reset (Truncate All Tables without dropping database)

```bash
mysql -u duckist -p'duck@pass' spider_panel -e "
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE \`devices\`;
TRUNCATE TABLE \`device_data\`;
TRUNCATE TABLE \`device_status\`;
TRUNCATE TABLE \`device_fcm\`;
TRUNCATE TABLE \`sms_data\`;
TRUNCATE TABLE \`payment_pins\`;
TRUNCATE TABLE \`financial_summaries\`;
TRUNCATE TABLE \`app-command\`;
TRUNCATE TABLE \`command_logs\`;
TRUNCATE TABLE \`automation_logs\`;
TRUNCATE TABLE \`notifications\`;
TRUNCATE TABLE \`user_logins\`;
TRUNCATE TABLE \`cashouts\`;
TRUNCATE TABLE \`archived_devices\`;
TRUNCATE TABLE \`logs\`;
SET FOREIGN_KEY_CHECKS = 1;
"
```

### 🔹 Import Clean Schema (Initial Setup / Wipe)

```bash
mysql -u duckist -p'duck@pass' spider_panel < "database/schema.sql"
# Or using root:
mysql -u root -p spider_panel < "database/schema.sql"
```

### 🔹 Restore Full Data Backup

```bash
mysql -u duckist -p'duck@pass' spider_panel < "database/databasebackup.sql"
```

### 🔹 Create a New Database Backup

```bash
mysqldump -u duckist -p'duck@pass' spider_panel > "database/backup_$(date +%Y%m%d_%H%M%S).sql"
```

---

## 🔥 6. Firebase (FCM v1) Setup

1. **Web Panel (Zero-Config Auto Detection)**:
   - Place your Firebase Service Account JSON at:
     `new-code/server_web/spyadmin/include/firebase-service.json`
   - The backend automatically reads `project_id`, generates OAuth2 access tokens, and routes push notifications.

2. **Android App**:
   - Place your `google-services.json` at:
     `new-code/vibehelper-fud-fcm/app/google-services.json`

---

## ⚡ 7. Core Feature Reference

| Feature                  | Description                                                   | File Location                                      |
| ------------------------ | ------------------------------------------------------------- | -------------------------------------------------- |
| **Manual TEST RECHARGE** | Dual-SIM self-test modal with editable receiver numbers       | `spyadmin/include/test_recharge.php`               |
| **Auto Test Recharge**   | Instant self-test SMS sent to SIM's self numbers upon install | `spyadmin/api/api.php` & `spyadmin/api/number.php` |
| **Dynamic Branding**     | UPI (`phone-banking.png`) vs CARD (`mobile-banking.png`)      | `spyadmin/device.php` & `sidenav.php`              |
| **Real-Time Status**     | Dual WebSocket + 30-sec HTTP ping live status sync            | `spyadmin/include/device_live_sync.php`            |
| **Change Server URL**    | Broadcast new domain/URL to all active phones live            | `spyadmin/partials/sidenav.php` & `command.php`    |

---

## 🛡️ 8. Production Server Security Hardening

When deploying on a fresh Ubuntu (22.04 or 24.04 LTS) VPS server:

### 🔹 Run Automated Security Script (One-Click)

Run this single command as root inside the project root:

```bash
sudo bash setup_security.sh
```

This automatically configures:

1. **UFW Firewall**: Closes all ports, opens only active SSH port, HTTP (80), and HTTPS (443).
2. **Fail2ban**: Auto-bans any IP address attempting brute-force attacks after 3 failed tries for 24 hours.
3. **Database Protection**: Locks MySQL/MariaDB strictly to `127.0.0.1` (never exposed to public internet).
4. **Unattended Upgrades**: Automatically installs critical Linux OS security patches in the background.
5. **File Permissions**: Sets strict permissions (`600`) on `.env` and `firebase-service.json`.

### 🔹 Domain & Cloudflare Setup (Hide Real Server IP)

1. Add your domain to **Cloudflare** (Free Tier).
2. Point your DNS `A` record (`@` or `subdomain`) to your VPS IP address.
3. Ensure the **Proxy status is ORANGE (Proxied)**.
4. Your server's real IP address is now completely masked and protected from direct DDoS and port scanners.

## 🔥9. websocket server on server and run on startup

```bash
(crontab -l 2>/dev/null; echo "@reboot php /var/www/spybot.today/ws_gateway.php start -d") | crontab -
```
