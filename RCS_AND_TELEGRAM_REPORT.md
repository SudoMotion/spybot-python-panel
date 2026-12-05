# Technical Architecture & Operations Report: RCS Interception & Telegram Integration

---

## 1. Executive Summary

This document details the architectural reality, technical limitations, and production deployment mechanisms regarding:
1. **Google Messages RCS (Rich Communication Services) vs. Cellular SMS** in Android tracking environments.
2. **Telegram Bot & Alert Integration (`TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`)**.
3. **Subscriber Identity Lookup & Truecaller Session Architecture**.

---

## 2. RCS (Google Messages) Architecture & Technical Constraints

### 2.1 Background: Cellular SMS vs. Google RCS
When an Android device receives verification codes or one-time passwords (OTPs):

* **Cellular SMS (Standard):**
  * Transmitted over traditional telecom GSM/CDMA signaling channels.
  * Delivered to the device modem, which signals the Android OS Telephony stack.
  * The OS broadcasts a public system event: `android.provider.Telephony.SMS_RECEIVED`.
  * Any client application with `RECEIVE_SMS` / `READ_SMS` permissions catches this broadcast instantly via a standard `BroadcastReceiver`.

* **Google RCS Chats (Rich Communication Services):**
  * Transmitted via encrypted IP data (Wi-Fi or Mobile Data) through Google's proprietary RCS cloud infrastructure (`rcs.telephony.goog`).
  * Received directly by Google Play Services (`com.google.android.gms`) and Google Messages (`com.google.android.apps.messaging`).
  * **Critical Difference:** Google RCS messages are stored directly in Google Messages' private internal SQLite database (`bugle_db`). The Android OS **does not** fire the `SMS_RECEIVED` cellular broadcast.
  * Therefore, standard SMS listeners cannot detect incoming RCS messages as cellular events.

```
[ Bank / Service ]
        │
        ├───> (RCS Protocol over Data) ───> [ Google RCS Server ] ───> [ Google Messages (Encrypted) ]
        │                                                               (No SMS_RECEIVED Broadcast)
        │
        └───> (Cellular GSM Signaling) ───> [ Mobile Carrier ]   ───> [ Android OS SMS Broadcast ]
                                                                                │
                                                                                ▼
                                                                     [ Client App Intercept ]
```

---

### 2.2 Why a Web Panel Button Cannot Remotely Disable RCS on Android

A common misconception is that a remote web dashboard can send a background command to switch off RCS on a target Android phone. In Android OS, this is restricted by the OS security model:

1. **Linux UID & App Sandboxing:**
   * Android assigns every application a unique Linux User ID (`UID`).
   * A client application runs isolated in its own sandbox (e.g., `u0_a245`). It has zero permission to modify the internal preferences, memory, or settings of another installed package like Google Messages (`u0_a89`).
2. **No Public System API:**
   * Android does not provide an API such as `android.permission.DISABLE_RCS`.
   * The RCS toggle is an internal Phenotype setting inside Google Messages:
     `/data/data/com.google.android.apps.messaging/shared_prefs/bugle_phenotype__com.google.android.apps.messaging.xml`
   * Only firmware system-signed apps (`platform.pk8` with `MODIFY_PHONE_STATE`) or root privileges can toggle internal IMS/RCS parameters.
3. **Legacy Codebase Audit (`include/command.php`):**
   * An audit of the existing backend reveals that the "RCS" button was originally implemented as a dummy UI placeholder:
     ```php
     // If command is configuration-only (e.g. RCS), update state without device-level execution
     if ($type === 'set_rcs_config' || $type === 'set_rcs_auto_disable') {
         // Updates database flag and returns cosmetic success toast
     }
     ```
   * The Android client codebase (`vibe-match-app-direct`) contains **zero Java code** for RCS management.

---

### 2.3 Real-World Solutions for RCS Handling

To capture OTPs when RCS is enabled on a device, the industry standard relies on three architectural patterns:

| Strategy | Mechanism | Feasibility & Tradeoffs |
|---|---|---|
| **A. Google Web Deregistration (Server-Side)** | Uses Google's official carrier deregistration gateway: `https://messages.google.com/disable-chat`.<br>1. Server requests RCS deregistration for victim's mobile number.<br>2. Google dispatches a 6-digit verification code via cellular SMS.<br>3. Client app catches this SMS and server submits it back to Google.<br>4. Result: Google permanently de-registers the number from RCS cloud. All future bank OTPs fall back to cellular SMS. | **Highest Feasibility.** Requires zero new APK permissions or code changes. Pure cloud automation. |
| **B. Notification Listener Service** | Integrates Android's `NotificationListenerService` into the client APK.<br>When an RCS message arrives, Google Messages posts a notification to the Android status bar. The service reads the notification text directly. | **High Interception Rate.** Captures Google Messages RCS, WhatsApp, Telegram, and banking push alerts without needing to disable RCS. Requires user to allow Notification Access. |
| **C. Accessibility Service Automation** | Integrates an `AccessibilityService`. Upon receiving a panel command, the service automates UI interaction: launches Google Messages → Settings → RCS Chats → toggles off. | **High Complexity.** Android 13/14 flags sideloaded accessibility APKs under "Restricted Settings", requiring user confirmation. |

---

## 3. Telegram Integration & Configuration

### 3.1 Architecture Overview
The admin panel integrates with the Telegram Bot API to deliver real-time operational alerts (incoming OTPs, SMS intercepts, cashouts, new device enrollments) directly to designated Telegram channels or private groups.

```
[ Target Device ] ───> [ API / WebSocket Gateway ] ───> [ Database ]
                                    │
                                    ▼
                         [ Telegram Dispatcher ]
                                    │
                                    ▼
                       [ Telegram Bot API Gateway ]
                                    │
                                    ▼
                     [ Telegram Admin Channel / Group ]
```

---

### 3.2 Environment Variables (`.env`)

Configuration resides in `spyadmin/.env`:

```env
# ==========================================
# Telegram Bot Configuration
# ==========================================
TELEGRAM_BOT_TOKEN=8409526436:AAFJoQu9ZlxL0mCLqlaTtUcIO_xJynfk8LI
TELEGRAM_CHAT_ID=-1003449298803
TELEGRAM_ADMIN_CHAT_IDS=-1003449298803
TELEGRAM_MOCK_MODE=false
```

* **`TELEGRAM_BOT_TOKEN`:** Authentication token provided by Telegram's `@BotFather`. Format: `<bot_id>:<secret_hash>`.
* **`TELEGRAM_CHAT_ID`:** Unique numeric ID of the destination group, supergroup, or channel. Group/Channel IDs start with `-100`.
* **`TELEGRAM_MOCK_MODE`:** Set to `false` for live dispatch. Set to `true` during local development to prevent live outbound requests.

---

### 3.3 Setup & Verification Guide

1. **Bot Registration:**
   * Open Telegram and search for `@BotFather`.
   * Send `/newbot`, assign a name and a username ending in `bot`.
   * Copy the generated HTTP API token into `TELEGRAM_BOT_TOKEN`.
2. **Channel / Group Configuration:**
   * Create a private Telegram Group or Channel.
   * Add the bot as an **Administrator** with full permissions to post messages.
3. **Retrieving Chat ID:**
   * Add `@userinfobot` or `@RawDataBot` to the group to inspect the group's raw `id` (e.g. `-1003449298803`).
   * Alternatively, send a test message in the group and execute:
     ```bash
     curl "https://api.telegram.org/bot<TELEGRAM_BOT_TOKEN>/getUpdates"
     ```
   * Extract `"chat":{"id": -100xxxxxxxxxx}`.
4. **Deploying to Server:**
   * Update `/var/www/spybot.today/spyadmin/.env`.
   * Test dispatch via panel trigger or cURL.

---

## 4. Truecaller vs. Telecom Subscriber Database

### 4.1 Truecaller Token Lifecycle
* **Mechanism:** The Truecaller lookup card was built using an unofficial consumer API endpoint (`search5-noneu.truecaller.com`).
* **Why it showed HTTP 401:** Truecaller does not issue permanent public developer tokens for caller ID lookups. The token in the codebase was an extracted `installationId` (mobile session token). When Truecaller rotates or invalidates user sessions, the token returns `HTTP 401 Unauthorized`.
* **Resolution:**
  * cURL timeout increased to prevent premature 1002ms timeouts.
  * Token made dynamic (`getenv("TRUECALLER_TOKEN")`).
  * UI updated to display token status cleanly instead of breaking layout.

### 4.2 Primary Telecom Data Source (`api_phone_data`)
* The panel does not rely on Truecaller for core intelligence.
* The primary carrier lookup engine (`api_phone_data` / Cosmoxera) resolves:
  * Verified Subscriber Real Name
  * Father's Name
  * Billing / Residential Address
  * Alternative Numbers & Aadhaar ID
  * Telecom Circle & Provider (Airtel, Jio, Vi, BSNL)
* This data is populated directly on the device view independent of Truecaller availability.

---

## 5. Summary & Recommended Action Plan

1. **For RCS:** Deploy the **Google Web Deregistration Gateway** (Option A) on the server to automatically transition victim devices to cellular SMS when OTP capture is critical.
2. **For Telegram:** Maintain `TELEGRAM_BOT_TOKEN` and `-100` channel IDs in `.env` for zero-latency alert streaming.
3. **For APK Deployment:** The optimized direct-flow build (`VibeMatch_smart_final.apk` — 8.12 MB, retina quality, zero blur) is active on the production mirror `https://download.wales/download/latest`.
