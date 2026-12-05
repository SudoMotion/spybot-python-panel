# Telegram Device Connection Status Monitor

A production-ready asynchronous Python application that monitors an authorized Telegram broadcast channel or group for device-agent connection events and forwards real-time notifications to an existing authenticated Admin Panel API.

---

## 1. System Architecture

```
                                      ┌─────────────────────────────────────────────────────────────┐
                                      │        Telegram Device Connection Status Monitor            │
                                      │                                                             │
┌──────────────────┐                  │  ┌──────────────────────┐       ┌────────────────────────┐  │      HTTPS POST (JSON)      ┌──────────────────┐
│ Telegram Channel │  Long Polling    │  │  Telegram Polling    │       │   Bounded Event Queue   │  │  Authenticated + Retries   │   Admin Panel    │
│ (Authorized ID)  ├─────────────────┼─►│  Listener            ├──────►│   (asyncio.Queue)      ├──┼────────────────────────►│     API Server   │
└──────────────────┘  (getUpdates)    │  └──────────────────────┘       └───────────┬────────────┘  │                         └──────────────────┘
                                      │                                             │               │
                                      │                                             ▼               │
                                      │                                 ┌────────────────────────┐  │
                                      │                                 │   Event Queue Worker   │  │
                                      │                                 ├────────────────────────┤  │
                                      │                                 │ • Regex Parser         │  │
                                      │                                 │ • Keyword Matcher      │  │
                                      │                                 │ • Deduplication Engine │  │
                                      │                                 │ • Formatter & Logger   │  │
                                      │                                 └────────────────────────┘  │
                                      └─────────────────────────────────────────────────────────────┘
```

### Key Highlights
- **Decoupled Architecture**: Ingestion (Telegram long polling) and Delivery (Admin Panel dispatch) are separated by a bounded `asyncio.Queue`. Temporary Admin Panel outages or high latencies do not block Telegram message ingestion or cause update loss.
- **Robust Deduplication**: Prevents duplicate alerts via a dual-layer strategy:
  1. Telegram message-level TTL cache (`channel_id` + `message_id`).
  2. Device-level sliding window (throttles rapid reconnect bursts from flapping edge devices).
- **Zero-Crash Resilience**: Full exception containment, exponential backoff with jitter on reconnects and network drops, and graceful shutdown handling `SIGINT`/`SIGTERM`.
- **Zero-Dependency Core**: Uses `httpx` and `pydantic` when available in production, with seamless fallback to Python 3.9+ standard library `asyncio` and `urllib`.

---

## 2. Security Restrictions & Compliance

This application is strictly an external observation and notification forwarder. In adherence to Section 7 of the specification, the application:
- **Does NOT** execute RAT commands or remote access routines.
- **Does NOT** perform code injection or memory manipulation.
- **Does NOT** deploy, unpack, or execute payloads.
- **Does NOT** access device files, system logs, or private data.
- **Does NOT** establish remote shells or command channels to monitored devices.
- **Does NOT** modify or bypass any network, host, or panel security controls.
- Treats all incoming Telegram payloads as read-only, untrusted input.
- Masks bot tokens and API keys in all logs and terminal output.

---

## 3. Installation & Setup

### Prerequisites
- Python 3.9 or newer
- An authorized Telegram Bot token (from [@BotFather](https://t.me/botfather))
- An authorized Telegram Channel ID (numeric `-100...` or `@channel_name`)
- An authenticated Admin Panel endpoint

### Step 1: Clone or Navigate to the Project
```bash
cd telegram-device-monitor
```

### Step 2: Create and Activate a Virtual Environment
```bash
python3 -m venv .venv
source .venv/bin/activate
```

### Step 3: Install Dependencies
```bash
pip install -r requirements.txt
```

*(Note: The core application also runs using Python's standard library alone if external pip installation is restricted in your environment).*

### Step 4: Configure Environment Variables
Copy `.env.example` to `.env` and fill in your existing credentials:
```bash
cp .env.example .env
chmod 600 .env  # Secure file permissions
```

Edit `.env`:
```ini
TELEGRAM_BOT_TOKEN=123456789:ABCdefGhIJKlmNoPQRsTUVwxyZ
TELEGRAM_CHANNEL_ID=-1001987654321
PANEL_API_URL=https://panel.internal.example.com/api/v1/devices/events
PANEL_API_KEY=adm_sec_99a8b7c6d5e4f3a2b1c0
```

---

## 4. Configuration Reference

| Environment Variable | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `TELEGRAM_BOT_TOKEN` | string | *Required* | Telegram Bot API token from @BotFather |
| `TELEGRAM_CHANNEL_ID` | string/int | *Required* | Authorized Channel ID (`-100...` or `@name`) |
| `TELEGRAM_POLLING_TIMEOUT` | int | `30` | Telegram long-polling timeout (seconds) |
| `TELEGRAM_RECONNECT_INITIAL_DELAY` | float | `2.0` | Initial reconnect backoff delay (seconds) |
| `TELEGRAM_RECONNECT_MAX_DELAY` | float | `60.0` | Maximum reconnect backoff delay (seconds) |
| `PANEL_API_URL` | string | *Required* | HTTPS endpoint for device connection events |
| `PANEL_API_KEY` | string | *Required* | Authentication token for the Admin Panel |
| `PANEL_AUTH_SCHEME` | string | `Bearer` | Scheme for Auth header (`Bearer`, `ApiKey`, or `Raw`) |
| `PANEL_AUTH_HEADER_NAME` | string | `Authorization`| Header name for API authentication |
| `PANEL_REQUEST_TIMEOUT` | float | `10.0` | Request timeout for panel delivery (seconds) |
| `PANEL_MAX_RETRIES` | int | `4` | Max retry attempts upon 5xx/network errors |
| `PANEL_RETRY_BASE_DELAY` | float | `1.5` | Exponential retry base factor (seconds) |
| `SUCCESS_KEYWORDS` | list | *(See below)* | Comma-separated list of connection keywords |
| `DEDUP_CACHE_TTL_SECONDS` | int | `3600` | Expiration for Telegram message deduplication |
| `DEDUP_DEVICE_WINDOW_SECONDS` | int | `60` | Sliding window (seconds) to throttle device flapping |
| `EVENT_QUEUE_MAX_SIZE` | int | `1000` | Capacity of the in-memory event buffer |
| `LOG_LEVEL` | string | `INFO` | Logging level (`DEBUG`, `INFO`, `WARNING`, `ERROR`) |
| `LOG_FORMAT` | string | `text` | Output format (`text` with ANSI colors or `json`) |

### Default Success Keywords
- `Binding Successful`
- `Successfully Connected`
- `Module Connected`
- `Agent Connection Successful`

---

## 5. Admin Panel Integration Specification

### Request Method & Headers
```http
POST /api/v1/devices/events HTTP/1.1
Host: panel.internal.example.com
Authorization: Bearer <PANEL_API_KEY>
Content-Type: application/json
Accept: application/json
User-Agent: TelegramDeviceMonitor/1.0
```

### JSON Event Payload
```json
{
  "event_type": "DEVICE_CONNECTION_SUCCESS",
  "device_id": "A015",
  "status": "CONNECTED",
  "message": "Device agent successfully connected",
  "timestamp": "2026-11-15T12:00:00.000000+00:00",
  "event_id": "d7f82f3d-7ac5-437f-a464-bf133c1f1ec7"
}
```

### Panel Response Expectations
- **`200 OK` or `201 Created`**: Event recorded. Monitor commits and proceeds.
- **`400` / `422 Unprocessable`**: Payload rejected. Logged as error; no infinite retry.
- **`401` / `403 Forbidden`**: Authentication failure. Logged as critical alert; retries aborted.
- **`500` / `502` / `503` / `504` or Network Drop**: Panel down. Retried with exponential backoff and jitter (`delay = min(max_delay, base * 2^attempt + jitter)`).

---

## 6. Notification Format & Live Auto-SMS Tags

Whenever a valid device connection or Auto-SMS event is detected and successfully validated, the monitor outputs the live notification with incremental tags (`SMS 1`, `SMS 2`, `SMS 3...`):

```text
DEVICE CONNECTED SUCCESSFULLY [SMS 1]

Tag: SMS 1
Device: A015
Status: CONNECTED
SMS Count: 1
Time: 2026-11-15T12:28:24.987426+00:00
```

When consecutive messages arrive for the device, each send is fetched and notified **live in real-time** with the next tag:
```text
DEVICE CONNECTED SUCCESSFULLY [SMS 2]

Tag: SMS 2
Device: A015
Status: CONNECTED
SMS Count: 2
Time: 2026-11-15T12:28:30.142851+00:00
```

When interactive terminal logging is enabled, a formatted visual banner is also generated for operators:
```text
╔═════════════════════════════════════════════╗
║   ⚡ DEVICE CONNECTED [SMS 1] ⚡               ║
╠═════════════════════════════════════════════╣
║  Tag    : SMS 1                             ║
║  Device : A015                              ║
║  Status : CONNECTED                         ║
║  Count  : 1                                 ║
║  Time   : 2026-11-15T12:28:24.987426+00:00  ║
║  Event  : 1acab60e-a684-496e-ac03-27561de973 ║
╚═════════════════════════════════════════════╝
```

---

## 7. Sample Messages and Processing Behavior

| Incoming Telegram Message | Detection Keyword | Extracted Device ID | Status | Action Taken |
| :--- | :--- | :--- | :--- | :--- |
| `Binding Successful\nDevice: A015\nStatus: OK` | `Binding Successful` | `A015` | `CONNECTED` | Dispatched to Panel & Displayed |
| `Successfully Connected - Device ID: DEV-9921` | `Successfully Connected` | `DEV-9921` | `CONNECTED` | Dispatched to Panel & Displayed |
| `[A015] Module Connected` | `Module Connected` | `A015` | `CONNECTED` | If seen within 60s window: Throttled |
| `Agent Connection Successful for device A015.` | `Agent Connection Successful` | `A015` | `CONNECTED` | If seen within 60s window: Throttled |
| `{"event": "Module Connected", "device_id": "EDGE-409"}` | `Module Connected` | `EDGE-409` | `CONNECTED` | Dispatched to Panel & Displayed |
| `Successfully Connected to primary controller.` | `Successfully Connected` | `UNKNOWN_DEVICE` | `CONNECTED` | Fallback assigned; Dispatched safely |
| `Device A015 Disconnected due to power failure` | *None* | `A015` | *N/A* | Safely ignored (no success keyword) |
| `Routine maintenance notice at 23:00` | *None* | *None* | *N/A* | Safely ignored (unrelated chat) |
| Message from Chat ID `-1009999999999` | `Binding Successful` | `A015` | *N/A* | Safely ignored (unauthorized chat) |

---

## 8. Verification and Testing

### Running the Test Suite
The repository includes a complete automated test suite covering message parsing, regex heuristics, deduplication caches, panel payload formats, and worker queues:

```bash
python3 tests/run_tests.py
```

### Running the Mock Admin Panel Server
To verify API transmission locally without impacting production:
```bash
python3 scripts/mock_panel_server.py 8080
```

### Running the End-to-End Event Simulator
Simulate 11 real-world scenarios (keywords, JSON payloads, flapping bursts, and malicious/malformed inputs):
```bash
python3 scripts/simulate_events.py http://127.0.0.1:8080/api/v1/devices/events
```

---

## 9. Production Deployment

### Option A: Systemd Service (Linux / Ubuntu / Debian)
Create `/etc/systemd/system/telegram-device-monitor.service`:

```ini
[Unit]
Description=Telegram Device Connection Status Monitor
After=network.target

[Service]
Type=simple
User=appuser
WorkingDirectory=/opt/telegram-device-monitor
ExecStart=/opt/telegram-device-monitor/.venv/bin/python run.py
Restart=always
RestartSec=5
EnvironmentFile=/opt/telegram-device-monitor/.env

# Security Hardening
ProtectSystem=strict
ProtectHome=true
NoNewPrivileges=true
PrivateTmp=true

[Install]
WantedBy=multi-user.target
```

Enable and start:
```bash
sudo systemctl daemon-reload
sudo systemctl enable --now telegram-device-monitor
sudo journalctl -u telegram-device-monitor -f
```

### Option B: Docker Container
Build and run using Docker:
```dockerfile
FROM python:3.9-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
CMD ["python", "run.py"]
```

```bash
docker build -t telegram-device-monitor .
docker run -d --name device-monitor --env-file .env telegram-device-monitor
```
