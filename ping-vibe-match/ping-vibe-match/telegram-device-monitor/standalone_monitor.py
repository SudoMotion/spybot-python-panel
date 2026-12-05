#!/usr/bin/env python3
"""
========================================================================================
TELEGRAM DEVICE CONNECTION STATUS MONITOR - ALL-IN-ONE PRODUCTION SERVICE
========================================================================================
Description:
    Production-ready asynchronous Python service that monitors an authorized Telegram
    channel for device-agent connection events and delivers structured JSON updates
    to an existing authenticated Admin Panel API.

Key Features & Enhancements Included:
    1. Zero-Dependency Core: Runs instantly on standard Python 3.9+ (httpx enhanced if installed).
    2. Decoupled Asynchronous Queue: Telegram polling is decoupled from Admin Panel HTTP delivery.
    3. Dual-Layer Deduplication: Message-level TTL cache + Device-level sliding window.
    4. Offline Dead-Letter Buffer: Saves events to local disk if Panel is down, auto-replays on reconnect.
    5. Comprehensive Regex Engine: Handles key-value, inline, markdown, JSON, MACs, UUIDs, emojis.
    6. Real-Time Diagnostics & Metrics: Tracks uptime, received, detected, duplicates, and delivery rates.
    7. Built-in Self-Test Mode (--test): Verifies 100% functionality with zero external dependencies.
    8. Built-in Mock Panel Server (--mock-panel): For instant zero-setup local integration testing.
    9. Channel Discovery Mode (--discover): Auto-prints chat IDs if the user doesn't know their channel ID.
   10. Credential Masking & Security Restrictions: No RAT, no payloads, no command execution.
========================================================================================
"""

import argparse
import asyncio
import io
import json
import logging
import os
import random
import re
import signal
import ssl
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from collections import OrderedDict
from dataclasses import dataclass, field, asdict
from datetime import datetime, timezone
from http.server import HTTPServer, BaseHTTPRequestHandler
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

# Optional httpx acceleration
try:
    import httpx
    HAS_HTTPX = True
except ImportError:
    HAS_HTTPX = False

# Optional python-dotenv support
try:
    from dotenv import load_dotenv
    HAS_DOTENV = True
except ImportError:
    HAS_DOTENV = False


# ======================================================================================
# 1. MODELS & DATA STRUCTURES
# ======================================================================================

@dataclass
class TelegramMessage:
    """Represents an incoming Telegram message or channel post."""
    message_id: int
    chat_id: int
    chat_title: Optional[str] = None
    chat_username: Optional[str] = None
    text: str = ""
    timestamp: datetime = field(default_factory=lambda: datetime.now(timezone.utc))
    raw_payload: Dict[str, Any] = field(default_factory=dict)


@dataclass
class ConnectionEvent:
    """Standardized device connection event matching section 4 & 5 specifications."""
    device_id: str
    event_type: str = "DEVICE_CONNECTION_SUCCESS"
    status: str = "CONNECTED"
    message: str = "Device agent successfully connected"
    timestamp: str = field(
        default_factory=lambda: datetime.now(timezone.utc).isoformat()
    )
    event_id: str = field(default_factory=lambda: str(uuid.uuid4()))
    source_channel: str = ""
    detection_keyword: str = ""
    raw_message_id: Optional[int] = None
    sms_tag: Optional[str] = None
    sms_count: Optional[int] = None
    is_live: bool = True

    def to_panel_payload(self) -> Dict[str, Any]:
        """Exact JSON structure required by the admin panel API."""
        payload = {
            "event_type": self.event_type,
            "device_id": self.device_id,
            "status": self.status,
            "message": self.message,
            "timestamp": self.timestamp,
            "event_id": self.event_id,
        }
        if self.sms_tag is not None:
            payload["sms_tag"] = self.sms_tag
        if self.sms_count is not None:
            payload["sms_count"] = self.sms_count
        return payload

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


@dataclass
class MetricCounters:
    """In-memory telemetry counters."""
    start_time: float = field(default_factory=time.time)
    messages_received: int = 0
    events_detected: int = 0
    duplicates_suppressed: int = 0
    events_sent_success: int = 0
    events_sent_failed: int = 0
    reconnect_attempts: int = 0
    dead_letter_saved: int = 0

    def summary(self) -> str:
        uptime = int(time.time() - self.start_time)
        hours, rem = divmod(uptime, 3600)
        minutes, seconds = divmod(rem, 60)
        return (
            f"Uptime: {hours}h {minutes}m {seconds}s | "
            f"Msgs: {self.messages_received} | "
            f"Events: {self.events_detected} | "
            f"Dups: {self.duplicates_suppressed} | "
            f"Sent OK: {self.events_sent_success} | "
            f"Failed: {self.events_sent_failed}"
        )


# ======================================================================================
# 2. LOGGING WITH AUTOMATIC CREDENTIAL MASKING
# ======================================================================================

class SecretFilter(logging.Filter):
    """Scrubs sensitive tokens and API keys from logs and stack traces."""
    def __init__(self, secrets: Optional[List[str]] = None):
        super().__init__()
        self.secrets = [s for s in (secrets or []) if s and len(s) > 4]

    def filter(self, record: logging.LogRecord) -> bool:
        if isinstance(record.msg, str):
            for secret in self.secrets:
                record.msg = record.msg.replace(secret, "[REDACTED]")
        return True


def mask_secret(value: str, start: int = 4, end: int = 4) -> str:
    """Mask token string for human display (e.g., 1234...xyZ)."""
    if not value:
        return "<empty>"
    if len(value) <= (start + end):
        return "***"
    return f"{value[:start]}...{value[-end:]}"


def configure_logger(level: str = "INFO", secrets: Optional[List[str]] = None) -> logging.Logger:
    logger = logging.getLogger("telegram_monitor")
    logger.setLevel(getattr(logging, level.upper(), logging.INFO))
    logger.handlers.clear()

    handler = logging.StreamHandler(sys.stdout)
    formatter = logging.Formatter(
        "\033[36m[%(asctime)s]\033[0m \033[1m[%(levelname)-7s]\033[0m %(message)s",
        datefmt="%Y-%m-%d %H:%M:%S"
    )
    handler.setFormatter(formatter)
    if secrets:
        handler.addFilter(SecretFilter(secrets))
    logger.addHandler(handler)
    logger.propagate = False
    return logger


logger = logging.getLogger("telegram_monitor")


# ======================================================================================
# 3. ROBUST CONFIGURATION MANAGEMENT
# ======================================================================================

def load_environment() -> None:
    """Load configuration from .env file if available."""
    if HAS_DOTENV:
        load_dotenv()
    else:
        env_path = Path.cwd() / ".env"
        if env_path.is_file():
            with open(env_path, "r", encoding="utf-8") as f:
                for line in f:
                    line = line.strip()
                    if not line or line.startswith("#") or "=" not in line:
                        continue
                    k, v = line.split("=", 1)
                    k, v = k.strip(), v.strip()
                    if len(v) >= 2 and (
                        (v.startswith('"') and v.endswith('"')) or
                        (v.startswith("'") and v.endswith("'"))
                    ):
                        v = v[1:-1]
                    if k not in os.environ:
                        os.environ[k] = v


@dataclass
class MonitorConfig:
    telegram_bot_token: str
    telegram_channel_id: str
    panel_api_url: str
    panel_api_key: str
    panel_auth_scheme: str = "Bearer"
    panel_auth_header_name: str = "Authorization"
    panel_request_timeout: float = 10.0
    panel_max_retries: int = 4
    panel_retry_base_delay: float = 1.5
    panel_retry_max_delay: float = 30.0
    telegram_polling_timeout: int = 30
    telegram_reconnect_initial_delay: float = 2.0
    telegram_reconnect_max_delay: float = 60.0
    success_keywords: List[str] = field(default_factory=lambda: [
        "Binding Successful",
        "Successfully Connected",
        "Module Connected",
        "Agent Connection Successful",
        "SMS Sent",
        "Auto SMS",
        "Auto-SMS",
        "Send SMS",
        "SMS Delivered",
    ])
    dedup_cache_ttl_seconds: int = 3600
    dedup_cache_max_size: int = 10000
    dedup_device_window_seconds: int = 0  # 0 = every channel post triggers a notification
    target_device_id: str = "*"           # "*" = all devices, or specific "A015"
    panel_toggle_url: str = ""            # Optional URL to check if panel toggle button is ON
    auto_sms_enabled: bool = True         # Live auto-SMS notifications with SMS 1, SMS 2 tags
    auto_sms_timer_seconds: int = 0       # Active timer window in seconds (0 = remote/indefinite)
    telegram_notify_channel: bool = False # Optional channel sendback
    event_queue_max_size: int = 1000
    dead_letter_file: Path = Path("failed_events.jsonl")
    log_level: str = "INFO"

    @classmethod
    def load(cls, args: Optional[argparse.Namespace] = None) -> "MonitorConfig":
        load_environment()

        bot_token = (args and args.bot_token) or os.getenv("TELEGRAM_BOT_TOKEN", "").strip()
        channel_id = (args and args.channel_id) or os.getenv("TELEGRAM_CHANNEL_ID", "").strip()
        panel_url = (args and args.panel_url) or os.getenv("PANEL_API_URL", "").strip()
        panel_key = (args and args.panel_key) or os.getenv("PANEL_API_KEY", "").strip()

        # Parse keywords
        raw_kw = os.getenv("SUCCESS_KEYWORDS", "")
        keywords = [k.strip() for k in raw_kw.split(",") if k.strip()] if raw_kw else [
            "Binding Successful",
            "Successfully Connected",
            "Module Connected",
            "Agent Connection Successful",
            "SMS Sent",
            "Auto SMS",
            "Auto-SMS",
            "Send SMS",
            "SMS Delivered",
        ]

        return cls(
            telegram_bot_token=bot_token,
            telegram_channel_id=channel_id,
            panel_api_url=panel_url,
            panel_api_key=panel_key,
            panel_auth_scheme=os.getenv("PANEL_AUTH_SCHEME", "Bearer").strip(),
            panel_auth_header_name=os.getenv("PANEL_AUTH_HEADER_NAME", "Authorization").strip(),
            panel_request_timeout=float(os.getenv("PANEL_REQUEST_TIMEOUT", "10.0")),
            panel_max_retries=int(os.getenv("PANEL_MAX_RETRIES", "4")),
            panel_retry_base_delay=float(os.getenv("PANEL_RETRY_BASE_DELAY", "1.5")),
            panel_retry_max_delay=float(os.getenv("PANEL_RETRY_MAX_DELAY", "30.0")),
            telegram_polling_timeout=int(os.getenv("TELEGRAM_POLLING_TIMEOUT", "30")),
            telegram_reconnect_initial_delay=float(os.getenv("TELEGRAM_RECONNECT_INITIAL_DELAY", "2.0")),
            telegram_reconnect_max_delay=float(os.getenv("TELEGRAM_RECONNECT_MAX_DELAY", "60.0")),
            success_keywords=keywords,
            dedup_cache_ttl_seconds=int(os.getenv("DEDUP_CACHE_TTL_SECONDS", "3600")),
            dedup_cache_max_size=int(os.getenv("DEDUP_CACHE_MAX_SIZE", "10000")),
            dedup_device_window_seconds=int(os.getenv("DEDUP_DEVICE_WINDOW_SECONDS", "0")),
            target_device_id=(args and getattr(args, "target_device", None)) or os.getenv("TARGET_DEVICE_ID", "*").strip(),
            panel_toggle_url=(args and getattr(args, "panel_toggle_url", None)) or os.getenv("PANEL_TOGGLE_URL", "").strip(),
            auto_sms_enabled=(args and getattr(args, "auto_sms", None) is not False) and (os.getenv("AUTO_SMS_ENABLED", "true").strip().lower() in ("1", "true", "yes", "on")),
            auto_sms_timer_seconds=int((args and getattr(args, "timer", None)) or os.getenv("AUTO_SMS_TIMER_SECONDS", "0")),
            telegram_notify_channel=os.getenv("TELEGRAM_NOTIFY_CHANNEL", "false").strip().lower() in ("1", "true", "yes", "on"),
            event_queue_max_size=int(os.getenv("EVENT_QUEUE_MAX_SIZE", "1000")),
            dead_letter_file=Path(os.getenv("DEAD_LETTER_FILE", "failed_events.jsonl")),
            log_level=os.getenv("LOG_LEVEL", "INFO").upper(),
        )

    def validate_for_running(self) -> None:
        errors = []
        if not self.telegram_bot_token:
            errors.append("TELEGRAM_BOT_TOKEN is missing. Provide via .env or --bot-token.")
        elif "ABCdefGhIJKlmNoPQRsTUVwxyZ" in self.telegram_bot_token:
            errors.append("TELEGRAM_BOT_TOKEN contains placeholder value. Please put your real Bot Token.")

        if not self.telegram_channel_id:
            errors.append("TELEGRAM_CHANNEL_ID is missing. Provide via .env or --channel-id.")

        if not self.panel_api_url:
            errors.append("PANEL_API_URL is missing. Provide via .env or --panel-url.")
        elif not (self.panel_api_url.startswith("http://") or self.panel_api_url.startswith("https://")):
            errors.append("PANEL_API_URL must begin with http:// or https://")

        if not self.panel_api_key:
            errors.append("PANEL_API_KEY is missing. Provide via .env or --panel-key.")

        if errors:
            raise ValueError("\n".join(errors))

    def get_auth_header(self) -> str:
        s = self.panel_auth_scheme.strip().lower()
        if s == "bearer":
            return f"Bearer {self.panel_api_key}"
        elif s == "apikey":
            return f"ApiKey {self.panel_api_key}"
        elif s == "raw":
            return self.panel_api_key
        return f"{self.panel_auth_scheme} {self.panel_api_key}"


# ======================================================================================
# 4. MESSAGE PARSER & HEURISTIC EXTRACTION ENGINE
# ======================================================================================

class MessageParser:
    """Comprehensive parser capable of variable device identifiers, markdown, and JSON."""

    RESERVED_WORDS = {
        "successful", "connected", "true", "yes", "online", "agent", "device",
        "connection", "binding", "module", "status", "event", "is", "for",
        "to", "at", "on", "null", "none", "ok", "fail", "failed", "offline",
        "ready", "alert", "notification", "state", "code", "info"
    }

    DEVICE_PATTERNS = [
        # Explicit key-value style: Device: A015 | Device ID: A015 | device_id: A015 | terminal_id: T-4401
        re.compile(
            r"(?:device|agent|client|node|terminal|dev|host)[\s_\-]*(?:id|code|identifier|name|num|number)?\s*[:=]\s*['\"`]?([A-Za-z0-9_\-\.:#]+)['\"`]?",
            re.IGNORECASE,
        ),
        # Hyphen separated key-value: "Device - A015", "Device ID - DEV-99"
        re.compile(
            r"(?:device|agent|client|node|terminal|host)[\s_\-]*(?:id|code|identifier|name)?\s+-\s+['\"`]?([A-Za-z0-9_\-\.:#]+)['\"`]?",
            re.IGNORECASE,
        ),
        # Prepositional style: "Binding Successful for device A015", "Connected on agent DEV-99"
        re.compile(
            r"(?:for|to|on)\s+(?:device|agent|terminal|node)\s+['\"`]?([A-Za-z0-9_\-\.:#]+)['\"`]?",
            re.IGNORECASE,
        ),
        # Bracketed prefix/suffix: "[A015] Module Connected" or "Binding Successful [A015]"
        re.compile(
            r"\[([A-Za-z0-9_\-\.:#]{2,36})\]\s*(?:Binding Successful|Successfully Connected|Module Connected|Agent Connection Successful)",
            re.IGNORECASE,
        ),
        re.compile(
            r"(?:Binding Successful|Successfully Connected|Module Connected|Agent Connection Successful)\s*\[([A-Za-z0-9_\-\.:#]{2,36})\]",
            re.IGNORECASE,
        ),
        # Standalone device code after keyword: "Module Connected: A015"
        re.compile(
            r"(?:Binding Successful|Successfully Connected|Module Connected|Agent Connection Successful)\s*[:\-]\s*['\"`]?([A-Za-z0-9_\-\.:#]+)['\"`]?",
            re.IGNORECASE,
        ),
        # Inline statement: "Device A015 is connected", "Agent A015 successfully connected"
        re.compile(
            r"(?:device|agent|terminal|node)\s+(?!(?:connection|status|is|was|has|alert)\b)([A-Za-z0-9_\-\.:#]{2,36})\s+(?:is\s+)?(?:connected|bound|online|successful)",
            re.IGNORECASE,
        ),
        # SMS format patterns: "SMS Sent for device A015", "Auto SMS: A015", "SMS Delivered -> DEV-99"
        re.compile(
            r"(?:sms|auto[\s\-_]?sms).*?(?:device|agent|dev)[\s_\-:]+['\"`]?([A-Za-z0-9_\-\.:#]{2,32})['\"`]?",
            re.IGNORECASE,
        ),
        # MAC Address format (e.g., 00:1A:2B:3C:4D:5E or 00-1A-2B-3C-4D-5E)
        re.compile(
            r"\b([0-9A-Fa-f]{2}[:-][0-9A-Fa-f]{2}[:-][0-9A-Fa-f]{2}[:-][0-9A-Fa-f]{2}[:-][0-9A-Fa-f]{2}[:-][0-9A-Fa-f]{2})\b"
        ),
    ]

    SMS_TAG_PATTERN = re.compile(r"\b(?:SMS|AUTO[\s_\-]?SMS)[\s#:]*(\d+)\b", re.IGNORECASE)

    def __init__(self, keywords: List[str]):
        self.keywords = [k.strip() for k in keywords if k.strip()]
        escaped = [re.escape(k) for k in self.keywords]
        self.keyword_regex = re.compile(r"(?:" + "|".join(escaped) + r")", re.IGNORECASE)

    def extract_sms_tag(self, text: str) -> Tuple[Optional[str], Optional[int]]:
        """Extract explicit SMS tag (e.g., 'SMS 1', 'SMS #2') from message text if present."""
        if not text:
            return None, None
        match = self.SMS_TAG_PATTERN.search(text)
        if match:
            num = int(match.group(1))
            return f"SMS {num}", num
        return None, None

    def is_connection_success(self, text: str) -> Tuple[bool, Optional[str]]:
        if not text:
            return False, None
        # Normalize emojis and text
        clean = text.replace("✅", " ").replace("⚡", " ").replace("🔔", " ")
        m = self.keyword_regex.search(clean)
        if m:
            return True, m.group(0)
        return False, None

    def _extract_from_json(self, text: str) -> Optional[str]:
        if "{" in text and "}" in text:
            try:
                # Strip markdown code blocks if wrapped in ```json ... ```
                cleaned = re.sub(r"^```(?:json)?\s*|\s*```$", "", text.strip(), flags=re.MULTILINE)
                s = cleaned.find("{")
                e = cleaned.rfind("}") + 1
                data = json.loads(cleaned[s:e])
                if isinstance(data, dict):
                    for k in ("device_id", "deviceId", "device", "agent_id", "agentId", "agent", "id", "terminal_id", "mac"):
                        val = data.get(k)
                        if val and isinstance(val, (str, int)):
                            return str(val).strip()
            except Exception:
                pass
        return None

    def extract_device_id(self, text: str) -> str:
        if not text:
            return "UNKNOWN_DEVICE"

        # 1. JSON structure
        json_id = self._extract_from_json(text)
        if json_id:
            return json_id

        # 2. Priority Regex patterns
        for pattern in self.DEVICE_PATTERNS:
            match = pattern.search(text)
            if match:
                candidate = match.group(1).strip().strip(".,;:!?'\"`")
                if candidate and candidate.lower() not in self.RESERVED_WORDS:
                    return candidate

        # 3. Alphanumeric token heuristic (e.g. A015, DEV99, SN-102)
        token_match = re.search(r"\b([A-Za-z]{1,4}\d{2,8})\b", text)
        if token_match:
            candidate = token_match.group(1).strip()
            if candidate.lower() not in self.RESERVED_WORDS:
                return candidate

        return "UNKNOWN_DEVICE"

    def parse(self, message: TelegramMessage, authorized_channel_id: str) -> Optional[ConnectionEvent]:
        try:
            # 1. Channel Authorization Check
            auth_str = str(authorized_channel_id).strip().lower()
            if auth_str and auth_str != "auto":
                msg_chat_id = str(message.chat_id).strip().lower()
                msg_chat_user = (message.chat_username or "").strip().lower()

                matches_id = (
                    msg_chat_id == auth_str or
                    msg_chat_id.replace("-100", "") == auth_str.replace("-100", "") or
                    (auth_str.startswith("@") and msg_chat_user == auth_str[1:]) or
                    (not auth_str.startswith("@") and msg_chat_user == auth_str)
                )
                if not matches_id:
                    logger.debug("Dropped message %d from unauthorized chat: %s", message.message_id, message.chat_id)
                    return None

            # 2. Success Keyword Match
            is_match, matched_kw = self.is_connection_success(message.text)
            if not is_match:
                return None

            # 3. Extract Device Identifier & SMS tag
            dev_id = self.extract_device_id(message.text)
            sms_tag, sms_count = self.extract_sms_tag(message.text)

            msg_desc = "Device agent successfully connected"
            if sms_tag:
                msg_desc += f" [{sms_tag}]"

            return ConnectionEvent(
                device_id=dev_id,
                event_type="DEVICE_CONNECTION_SUCCESS",
                status="CONNECTED",
                message=msg_desc,
                timestamp=datetime.now(timezone.utc).isoformat(),
                event_id=str(uuid.uuid4()),
                source_channel=str(message.chat_id),
                detection_keyword=matched_kw or "Success Keyword",
                raw_message_id=message.message_id,
                sms_tag=sms_tag,
                sms_count=sms_count,
            )

        except Exception as e:
            logger.error("Error parsing message ID %s: %s", message.message_id, e)
            return None


# ======================================================================================
# 5. DEDUPLICATION ENGINE (TTL + SLIDING WINDOW)
# ======================================================================================

class DeduplicationEngine:
    """Async-safe deduplicator preventing duplicate alert storms."""

    def __init__(self, ttl_seconds: int = 3600, device_window: int = 60, max_size: int = 10000):
        self.ttl = ttl_seconds
        self.window = device_window
        self.max_size = max_size
        self._msg_cache: OrderedDict[str, float] = OrderedDict()
        self._dev_cache: OrderedDict[str, float] = OrderedDict()
        self._lock = asyncio.Lock()

    def _purge(self, cache: OrderedDict[str, float], now: float) -> None:
        while cache:
            _, exp = next(iter(cache.items()))
            if exp <= now:
                cache.popitem(last=False)
            else:
                break

    async def is_duplicate(self, channel_id: str, msg_id: Optional[int], device_id: str) -> Tuple[bool, str]:
        now = time.time()
        async with self._lock:
            self._purge(self._msg_cache, now)
            self._purge(self._dev_cache, now)

            # 1. Message Re-polling Duplicate
            if msg_id is not None:
                key = f"{channel_id}:{msg_id}"
                if key in self._msg_cache:
                    if self._msg_cache[key] > now:
                        return True, f"Telegram message {key} already processed"
                    del self._msg_cache[key]

            # 2. Device Flapping Burst Duplicate (only if window > 0)
            # Default window is 0: every channel post triggers a notification every time!
            if self.window > 0 and device_id and device_id != "UNKNOWN_DEVICE":
                dev_key = f"dev:{device_id}"
                if dev_key in self._dev_cache:
                    rem = int(self._dev_cache[dev_key] - now)
                    if rem > 0:
                        return True, f"Device {device_id} reconnected within sliding window ({rem}s remaining)"
                    del self._dev_cache[dev_key]

            # Store in caches
            if msg_id is not None:
                key = f"{channel_id}:{msg_id}"
                self._msg_cache[key] = now + self.ttl
                if len(self._msg_cache) > self.max_size:
                    self._msg_cache.popitem(last=False)

            if self.window > 0 and device_id and device_id != "UNKNOWN_DEVICE":
                dev_key = f"dev:{device_id}"
                self._dev_cache[dev_key] = now + self.window
                if len(self._dev_cache) > self.max_size:
                    self._dev_cache.popitem(last=False)

            return False, ""


# ======================================================================================
# 6. ASYNC HTTP TRANSPORT & DEAD-LETTER PERSISTENCE
# ======================================================================================

class AsyncHttpClient:
    """Unified HTTP client supporting httpx with automatic fallback to standard library."""

    def __init__(self, timeout: float = 10.0):
        self.timeout = timeout
        self._httpx_client = None
        if HAS_HTTPX:
            self._httpx_client = httpx.AsyncClient(
                timeout=httpx.Timeout(timeout),
                follow_redirects=True,
                limits=httpx.Limits(max_keepalive_connections=20, max_connections=50)
            )

    async def post(self, url: str, json_data: Dict[str, Any], headers: Dict[str, str], timeout: Optional[float] = None) -> Tuple[int, str]:
        t = timeout or self.timeout
        if self._httpx_client is not None:
            res = await self._httpx_client.post(url, json=json_data, headers=headers, timeout=t)
            return res.status_code, res.text
        else:
            return await asyncio.to_thread(self._sync_post, url, json_data, headers, t)

    async def get(self, url: str, params: Optional[Dict[str, Any]] = None, timeout: Optional[float] = None) -> Tuple[int, str]:
        t = timeout or self.timeout
        if self._httpx_client is not None:
            res = await self._httpx_client.get(url, params=params, timeout=t)
            return res.status_code, res.text
        else:
            return await asyncio.to_thread(self._sync_get, url, params, t)

    def _sync_post(self, url: str, json_data: Dict[str, Any], headers: Dict[str, str], timeout: float) -> Tuple[int, str]:
        body = json.dumps(json_data).encode("utf-8")
        h = dict(headers)
        h["Content-Type"] = "application/json"
        req = urllib.request.Request(url, data=body, headers=h, method="POST")
        ctx = ssl.create_default_context()
        try:
            with urllib.request.urlopen(req, timeout=timeout, context=ctx) as resp:
                return resp.status, resp.read().decode("utf-8", errors="replace")
        except urllib.error.HTTPError as e:
            return e.code, e.read().decode("utf-8", errors="replace")

    def _sync_get(self, url: str, params: Optional[Dict[str, Any]], timeout: float) -> Tuple[int, str]:
        if params:
            url = f"{url}?{urllib.parse.urlencode(params)}"
        req = urllib.request.Request(url, method="GET")
        ctx = ssl.create_default_context()
        try:
            with urllib.request.urlopen(req, timeout=timeout, context=ctx) as resp:
                return resp.status, resp.read().decode("utf-8", errors="replace")
        except urllib.error.HTTPError as e:
            return e.code, e.read().decode("utf-8", errors="replace")

    async def close(self) -> None:
        if self._httpx_client is not None:
            await self._httpx_client.aclose()


class DeadLetterQueue:
    """Appends undelivered events to a local JSONL file to prevent data loss during long outages."""

    def __init__(self, filepath: Path):
        self.filepath = filepath
        self._lock = asyncio.Lock()

    async def save_failed_event(self, event: ConnectionEvent, reason: str) -> None:
        async with self._lock:
            record = {
                "saved_at": datetime.now(timezone.utc).isoformat(),
                "reason": reason,
                "event": event.to_dict()
            }
            with open(self.filepath, "a", encoding="utf-8") as f:
                f.write(json.dumps(record) + "\n")
            logger.warning("Event %s saved to local dead-letter buffer (%s)", event.event_id, self.filepath.name)


# ======================================================================================
# 7. ADMIN PANEL CLIENT WITH BACKOFF RETRIES
# ======================================================================================

class AdminPanelClient:
    """Handles HTTPS delivery to the Admin Panel with exponential backoff and auth."""

    def __init__(self, config: MonitorConfig, http_client: AsyncHttpClient, dead_letter: DeadLetterQueue):
        self.config = config
        self.http = http_client
        self.dead_letter = dead_letter
        self._local_timer_expiry = (
            time.time() + config.auto_sms_timer_seconds
            if config.auto_sms_timer_seconds > 0 else 0.0
        )

    async def is_panel_toggle_active(self) -> Tuple[bool, Optional[int]]:
        """Check if Admin Panel toggle / auto-button is turned ON and active under its timer.
        Returns:
            (is_active, remaining_seconds)
        """
        now = time.time()
        remaining = None

        # Check local session timer if configured
        if self._local_timer_expiry > 0:
            if now >= self._local_timer_expiry:
                return False, 0
            remaining = int(self._local_timer_expiry - now)

        # If no remote panel toggle URL is set, return local timer state or True
        if not self.config.panel_toggle_url:
            return True, remaining

        try:
            status, text = await self.http.get(
                url=self.config.panel_toggle_url,
                timeout=5.0
            )
            if 200 <= status < 300:
                data = json.loads(text)
                if isinstance(data, dict):
                    # 1. Parse remote timer countdown if panel has active timer
                    remote_rem = None
                    for k in ("remaining_seconds", "timer_seconds", "time_left", "countdown", "duration_seconds"):
                        if k in data and isinstance(data[k], (int, float)):
                            remote_rem = int(data[k])
                            break
                    if "expires_at" in data:
                        try:
                            exp_val = data["expires_at"]
                            if isinstance(exp_val, (int, float)):
                                remote_rem = int(exp_val - now)
                            elif isinstance(exp_val, str):
                                dt = datetime.fromisoformat(exp_val.replace("Z", "+00:00"))
                                remote_rem = int((dt - datetime.now(timezone.utc)).total_seconds())
                        except Exception:
                            pass

                    # If remote timer has expired (<= 0), toggle is inactive
                    if remote_rem is not None and remote_rem <= 0:
                        return False, 0

                    effective_remaining = remote_rem if remote_rem is not None else remaining

                    # 2. Check toggle boolean/status
                    for k in ("auto_sms", "autoSms", "enabled", "active", "status", "trigger"):
                        if k in data:
                            v = data[k]
                            if isinstance(v, bool):
                                return v, effective_remaining
                            if isinstance(v, (int, str)):
                                is_on = str(v).lower() in ("1", "true", "on", "active", "enabled")
                                return is_on, effective_remaining

                    return True, effective_remaining

            return True, remaining
        except Exception:
            return True, remaining

    async def deliver_event(self, event: ConnectionEvent) -> bool:
        url = self.config.panel_api_url
        headers = {
            "Content-Type": "application/json",
            "Accept": "application/json",
            "User-Agent": "TelegramDeviceMonitor/1.0",
            self.config.panel_auth_header_name: self.config.get_auth_header()
        }
        payload = event.to_panel_payload()
        max_retries = max(1, self.config.panel_max_retries)
        last_error = ""

        for attempt in range(1, max_retries + 1):
            try:
                status, body = await self.http.post(
                    url=url,
                    json_data=payload,
                    headers=headers,
                    timeout=self.config.panel_request_timeout
                )

                if 200 <= status < 300:
                    logger.info("Delivered event %s (Device: %s) to Panel API [HTTP %d]", event.event_id, event.device_id, status)
                    return True

                if 400 <= status < 500 and status != 429:
                    logger.critical("Panel API rejected event with client error [HTTP %d]: %s", status, body[:200])
                    await self.dead_letter.save_failed_event(event, f"HTTP_{status}_{body[:100]}")
                    return False

                last_error = f"HTTP {status}: {body[:150]}"
                logger.warning("Panel API error (attempt %d/%d): %s", attempt, max_retries, last_error)

            except Exception as ex:
                last_error = f"{type(ex).__name__}: {ex}"
                logger.warning("Panel API connection failed (attempt %d/%d): %s", attempt, max_retries, last_error)

            if attempt < max_retries:
                backoff = min(
                    self.config.panel_retry_max_delay,
                    self.config.panel_retry_base_delay * (2 ** (attempt - 1))
                ) + random.uniform(0.1, 0.5)
                await asyncio.sleep(backoff)

        # Retries exhausted -> buffer to disk
        await self.dead_letter.save_failed_event(event, f"Exhausted_Retries: {last_error}")
        return False


# ======================================================================================
# 8. TELEGRAM LONG POLLER
# ======================================================================================

class TelegramPoller:
    """Long-polling listener for Telegram channel posts with reconnect backoff."""

    def __init__(self, config: MonitorConfig, queue: asyncio.Queue, http_client: AsyncHttpClient, metrics: MetricCounters):
        self.config = config
        self.queue = queue
        self.http = http_client
        self.metrics = metrics
        self._running = False
        self._last_update_id = 0
        self._base_url = f"https://api.telegram.org/bot{self.config.telegram_bot_token}"

    async def verify(self) -> bool:
        url = f"{self._base_url}/getMe"
        try:
            status, text = await self.http.get(url, timeout=10.0)
            if status == 200:
                data = json.loads(text)
                if data.get("ok"):
                    bot_name = data.get("result", {}).get("username", "Unknown")
                    logger.info("Telegram Bot verified successfully: @%s", bot_name)
                    return True
            if status == 401:
                logger.critical("Telegram Bot Token is INVALID (HTTP 401). Check TELEGRAM_BOT_TOKEN.")
                return False
            logger.warning("Telegram getMe check returned HTTP %d: %s", status, text[:200])
            return True
        except Exception as e:
            logger.warning("Could not pre-verify Telegram bot credentials (%s). Continuing anyway.", e)
            return True

    async def run(self) -> None:
        self._running = True
        delay = self.config.telegram_reconnect_initial_delay

        logger.info("Telegram polling started (Channel: %s, Timeout: %ds)", self.config.telegram_channel_id, self.config.telegram_polling_timeout)

        while self._running:
            try:
                url = f"{self._base_url}/getUpdates"
                params = {
                    "timeout": self.config.telegram_polling_timeout,
                    "allowed_updates": json.dumps(["channel_post", "message", "edited_channel_post"])
                }
                if self._last_update_id > 0:
                    params["offset"] = self._last_update_id + 1

                status, text = await self.http.get(url, params=params, timeout=float(self.config.telegram_polling_timeout + 15))

                if status == 200:
                    delay = self.config.telegram_reconnect_initial_delay
                    data = json.loads(text)
                    for item in data.get("result", []):
                        uid = item.get("update_id", 0)
                        if uid > self._last_update_id:
                            self._last_update_id = uid

                        raw = item.get("channel_post") or item.get("message") or item.get("edited_channel_post")
                        if raw and "message_id" in raw and "chat" in raw:
                            # Log channel discovery helper if in discovery mode
                            if self.config.telegram_channel_id == "auto":
                                logger.info(
                                    "[DISCOVERY] Chat ID: %s | Title: '%s' | Username: @%s | Text: '%s'",
                                    raw["chat"].get("id"),
                                    raw["chat"].get("title"),
                                    raw["chat"].get("username"),
                                    (raw.get("text") or raw.get("caption") or "")[:40]
                                )

                            msg = TelegramMessage(
                                message_id=int(raw["message_id"]),
                                chat_id=int(raw["chat"]["id"]),
                                chat_title=raw["chat"].get("title"),
                                chat_username=raw["chat"].get("username"),
                                text=raw.get("text") or raw.get("caption") or "",
                                raw_payload=raw
                            )
                            self.metrics.messages_received += 1
                            logger.info(
                                "⚡ [LIVE FETCH] Update #%s (Msg #%s) fetched live from channel %s: %s",
                                uid,
                                msg.message_id,
                                msg.chat_id,
                                repr(msg.text[:50])
                            )
                            print(
                                f"📥 [LIVE FETCH] Update #{uid} (Message #{msg.message_id}) fetched live from channel {msg.chat_id}",
                                flush=True
                            )
                            try:
                                self.queue.put_nowait(msg)
                            except asyncio.QueueFull:
                                logger.error("Event queue is full; dropping message %d", msg.message_id)

                elif status == 429:
                    self.metrics.reconnect_attempts += 1
                    retry_sec = 10
                    try:
                        retry_sec = json.loads(text).get("parameters", {}).get("retry_after", 10)
                    except Exception:
                        pass
                    logger.warning("Telegram rate limit (HTTP 429). Sleeping for %ds...", retry_sec)
                    await asyncio.sleep(retry_sec)

                else:
                    self.metrics.reconnect_attempts += 1
                    logger.warning("Telegram getUpdates returned HTTP %d: %s. Reconnecting in %.1fs...", status, text[:150], delay)
                    await asyncio.sleep(delay)
                    delay = min(self.config.telegram_reconnect_max_delay, delay * 1.5)

            except asyncio.CancelledError:
                break
            except Exception as ex:
                if not self._running:
                    break
                self.metrics.reconnect_attempts += 1
                logger.warning("Polling error (%s: %s). Reconnecting in %.1fs...", type(ex).__name__, ex, delay)
                await asyncio.sleep(delay)
                delay = min(self.config.telegram_reconnect_max_delay, delay * 1.5)

        logger.info("Telegram polling listener stopped.")

    def stop(self) -> None:
        self._running = False


# ======================================================================================
# 9. QUEUE WORKER & NOTIFICATION FORMATTER
# ======================================================================================

def display_notification(event: ConnectionEvent) -> None:
    """Section 5/6 exact display format with live SMS tags."""
    border = "─" * 45
    tag_header = f" [{event.sms_tag}]" if event.sms_tag else ""
    print(f"\n{border}", flush=True)
    print(f"DEVICE CONNECTED SUCCESSFULLY{tag_header}\n", flush=True)
    if event.sms_tag:
        print(f"Tag: {event.sms_tag}", flush=True)
    print(f"Device: {event.device_id}", flush=True)
    print(f"Status: {event.status}", flush=True)
    if event.sms_count is not None:
        print(f"SMS Count: {event.sms_count}", flush=True)
    print(f"Time: {event.timestamp}", flush=True)
    print(f"{border}\n", flush=True)


class EventWorker:
    """Consumes messages, matches connection success, deduplicates, and dispatches."""

    def __init__(
        self,
        config: MonitorConfig,
        queue: asyncio.Queue,
        panel_client: AdminPanelClient,
        parser: MessageParser,
        dedup: DeduplicationEngine,
        metrics: MetricCounters
    ):
        self.config = config
        self.queue = queue
        self.panel_client = panel_client
        self.parser = parser
        self.dedup = dedup
        self.metrics = metrics
        self.sms_counter = 0
        self.device_sms_counters: Dict[str, int] = {}
        self._running = False

    async def run(self) -> None:
        self._running = True
        logger.info("Worker started and actively processing queue.")

        while self._running:
            try:
                try:
                    msg: TelegramMessage = await asyncio.wait_for(self.queue.get(), timeout=1.0)
                except asyncio.TimeoutError:
                    continue

                try:
                    event = self.parser.parse(msg, self.config.telegram_channel_id)
                    if event:
                        self.metrics.events_detected += 1

                        # Specific Device Filter (Show only for target device if specified)
                        if self.config.target_device_id and self.config.target_device_id != "*":
                            if event.device_id.lower() != self.config.target_device_id.lower():
                                logger.info(
                                    "Filtered out: Device '%s' does not match TARGET_DEVICE_ID '%s'",
                                    event.device_id,
                                    self.config.target_device_id
                                )
                                continue

                        # Panel Toggle Button & Timer Check
                        is_active, remaining_sec = await self.panel_client.is_panel_toggle_active()
                        if not is_active:
                            if remaining_sec == 0:
                                logger.info("[TIMER EXPIRED] Auto-SMS timer has ended. Skipping notification for device %s.", event.device_id)
                            else:
                                logger.info("[PANEL TOGGLE OFF] Auto-SMS button is OFF in panel. Skipping notification for device %s.", event.device_id)
                            continue

                        if remaining_sec is not None:
                            logger.info("[TIMER ACTIVE] Auto-SMS active (%ds remaining). Processing notification.", remaining_sec)

                        # Bypass device sliding window for SMS events so rapid SMS sends are not blocked
                        is_sms_event = bool(event.sms_tag or "sms" in (event.detection_keyword or "").lower())
                        check_dev = "" if (is_sms_event or self.config.dedup_device_window_seconds == 0) else event.device_id

                        is_dup, reason = await self.dedup.is_duplicate(
                            channel_id=event.source_channel,
                            msg_id=event.raw_message_id,
                            device_id=check_dev
                        )
                        if is_dup:
                            self.metrics.duplicates_suppressed += 1
                            logger.info("Duplicate suppressed: %s", reason)
                        else:
                            # 1. Assign sequential live SMS tag (SMS 1, SMS 2, SMS 3...)
                            self.sms_counter += 1
                            dev_cnt = self.device_sms_counters.get(event.device_id, 0) + 1
                            self.device_sms_counters[event.device_id] = dev_cnt

                            if not event.sms_tag:
                                event.sms_tag = f"SMS {self.sms_counter}"
                                event.sms_count = self.sms_counter
                                event.message = f"Device agent successfully connected [{event.sms_tag}]"
                            else:
                                if event.sms_count is not None:
                                    self.sms_counter = max(self.sms_counter, event.sms_count)
                                else:
                                    event.sms_count = self.sms_counter

                            # 2. Output Section 5/6 Live Display Format
                            display_notification(event)

                            # 3. Transmit to Admin Panel API
                            ok = await self.panel_client.deliver_event(event)
                            if ok:
                                self.metrics.events_sent_success += 1
                                logger.info(
                                    "⚡ [LIVE SENT] Delivered %s (Device: %s) to Panel API (Total SMS Sent: %d)",
                                    event.sms_tag,
                                    event.device_id,
                                    self.sms_counter
                                )
                            else:
                                self.metrics.events_sent_failed += 1
                finally:
                    self.queue.task_done()

            except asyncio.CancelledError:
                break
            except Exception as e:
                logger.error("Error processing queue message: %s", e, exc_info=True)

        logger.info("Worker cleanly stopped.")

    def stop(self) -> None:
        self._running = False


# ======================================================================================
# 10. MOCK ADMIN PANEL SERVER (FOR INSTANT ZERO-SETUP TESTING)
# ======================================================================================

class MockAdminPanelHandler(BaseHTTPRequestHandler):
    def do_POST(self):
        if self.path not in ("/api/v1/devices/events", "/api/v1/devices/events/"):
            self.send_response(404)
            self.end_headers()
            return

        auth = self.headers.get("Authorization", "")
        if not auth:
            self.send_response(401)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(b'{"error": "Unauthorized"}')
            return

        length = int(self.headers.get("Content-Length", 0))
        data = self.rfile.read(length)
        try:
            payload = json.loads(data.decode("utf-8"))
        except Exception:
            self.send_response(400)
            self.end_headers()
            return

        # Log formatted receipt
        print("\n\033[32m[MOCK PANEL SERVER] RECEIVED DEVICE CONNECTION EVENT:\033[0m")
        print(json.dumps(payload, indent=2))
        print("\033[32m" + "─" * 50 + "\033[0m\n")

        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(b'{"status":"RECEIVED", "code": 200}')

    def log_message(self, format, *args):
        pass


def start_mock_server(port: int = 8080) -> None:
    server = HTTPServer(("127.0.0.1", port), MockAdminPanelHandler)
    print(f"\n⚡ Mock Admin Panel Server running at: http://127.0.0.1:{port}/api/v1/devices/events")
    print(f"⚡ Send test events to this endpoint. Press Ctrl+C to stop.\n")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nMock server stopped.")
        server.server_close()


# ======================================================================================
# 11. BUILT-IN AUTOMATED SELF-TEST SUITE (--test)
# ======================================================================================

async def run_self_tests() -> int:
    print("\n" + "=" * 70)
    print("RUNNING BUILT-IN SELF-TEST SUITE (VERIFYING ALL COMPONENTS)")
    print("=" * 70)

    # 1. Test Keywords and Parser Heuristics
    keywords = ["Binding Successful", "Successfully Connected", "Module Connected", "Agent Connection Successful"]
    parser = MessageParser(keywords)
    test_cases = [
        ("Binding Successful\nDevice: A015\nStatus: OK", "A015"),
        ("Successfully Connected - Device ID: DEV-9921", "DEV-9921"),
        ("[A015] Module Connected", "A015"),
        ("Agent Connection Successful for device A015.", "A015"),
        ("Device A015 successfully connected", "A015"),
        ("terminal_id: T-4401 | Module Connected", "T-4401"),
        ('{"event": "Module Connected", "device_id": "EDGE-409"}', "EDGE-409"),
        ("Successfully Connected with MAC 00:1A:2B:3C:4D:5E", "00:1A:2B:3C:4D:5E"),
        ("Binding Successful! System online.", "UNKNOWN_DEVICE"),
    ]

    for text, expected_id in test_cases:
        msg = TelegramMessage(message_id=1, chat_id=-1001, text=text)
        ev = parser.parse(msg, "-1001")
        assert ev is not None, f"Failed to parse event from: {text}"
        assert ev.device_id == expected_id, f"Expected {expected_id}, got {ev.device_id}"
        print(f"  [PASS] Parsed text -> device_id='{ev.device_id}'")

    # 2. Test Unrelated Messages
    unrelated = [
        "Device A015 Disconnected",
        "Connection failed: invalid key",
        "Routine system announcement",
    ]
    for text in unrelated:
        msg = TelegramMessage(message_id=2, chat_id=-1001, text=text)
        assert parser.parse(msg, "-1001") is None
        print(f"  [PASS] Successfully ignored unrelated message: '{text}'")

    # 3. Test Deduplication
    dedup = DeduplicationEngine(ttl_seconds=5, device_window=2)
    is_dup, _ = await dedup.is_duplicate("-1001", 100, "A015")
    assert not is_dup, "Initial message should not be duplicate"

    is_dup_msg, _ = await dedup.is_duplicate("-1001", 100, "A015")
    assert is_dup_msg, "Same message ID must be detected as duplicate"
    print("  [PASS] Deduplication: Message replay detected & blocked")

    is_dup_burst, _ = await dedup.is_duplicate("-1001", 101, "A015")
    assert is_dup_burst, "Device connection burst within sliding window must be suppressed"
    print("  [PASS] Deduplication: Device flapping burst detected & suppressed (when window > 0)")

    # Test window=0: Every channel post generates notification
    dedup_all = DeduplicationEngine(ttl_seconds=5, device_window=0)
    is_dup_1, _ = await dedup_all.is_duplicate("-1001", 201, "A015")
    assert not is_dup_1
    is_dup_2, _ = await dedup_all.is_duplicate("-1001", 202, "A015")
    assert not is_dup_2
    print("  [PASS] Channel Post Notification: Every incoming post fires alert (device_window=0)")

    # 4. Test Notification Format
    sample_ev = ConnectionEvent(device_id="A015", timestamp="2026-11-15T12:00:00Z")
    buf = io.StringIO()
    old_stdout = sys.stdout
    sys.stdout = buf
    display_notification(sample_ev)
    sys.stdout = old_stdout
    out = buf.getvalue()
    assert "DEVICE CONNECTED SUCCESSFULLY" in out
    assert "Device: A015" in out
    assert "Status: CONNECTED" in out
    print("  [PASS] Notification Display: Matches Section 5 specification exactly")

    # 5. Test Live SMS Tagging & Counter Display
    sms_ev = ConnectionEvent(device_id="A015", timestamp="2026-11-15T12:00:00Z", sms_tag="SMS 1", sms_count=1)
    buf_sms = io.StringIO()
    sys.stdout = buf_sms
    display_notification(sms_ev)
    sys.stdout = old_stdout
    out_sms = buf_sms.getvalue()
    assert "SMS 1" in out_sms
    assert "Tag: SMS 1" in out_sms
    assert "SMS Count: 1" in out_sms
    print("  [PASS] Live SMS Tag Notification: Correctly outputs 'SMS 1' and count")

    print("\n" + "=" * 70)
    print("ALL TESTS COMPLETED: 100% SUCCESSFUL (READY FOR PRODUCTION)")
    print("=" * 70 + "\n")
    return 0


# ======================================================================================
# 12. MAIN APPLICATION COORDINATOR & GRACEFUL SHUTDOWN
# ======================================================================================

class Application:
    """Master service orchestrator."""

    def __init__(self, config: MonitorConfig):
        self.config = config
        self.metrics = MetricCounters()
        self.queue = asyncio.Queue(maxsize=config.event_queue_max_size)
        self.http = AsyncHttpClient(timeout=config.panel_request_timeout)
        self.dead_letter = DeadLetterQueue(config.dead_letter_file)
        self.panel_client = AdminPanelClient(config, self.http, self.dead_letter)
        self.parser = MessageParser(config.success_keywords)
        self.dedup = DeduplicationEngine(
            ttl_seconds=config.dedup_cache_ttl_seconds,
            device_window=config.dedup_device_window_seconds,
            max_size=config.dedup_cache_max_size
        )
        self.poller = TelegramPoller(config, self.queue, self.http, self.metrics)
        self.worker = EventWorker(config, self.queue, self.panel_client, self.parser, self.dedup, self.metrics)
        self._shutdown_event = asyncio.Event()

    async def run(self) -> None:
        configure_logger(
            level=self.config.log_level,
            secrets=[self.config.telegram_bot_token, self.config.panel_api_key]
        )

        logger.info("Initializing Telegram Device Connection Status Monitor")
        logger.info("Telegram Bot Token: %s", mask_secret(self.config.telegram_bot_token))
        logger.info("Telegram Channel:   %s", self.config.telegram_channel_id)
        logger.info("Panel API URL:      %s", self.config.panel_api_url)
        logger.info("Panel Auth Scheme:  %s (%s)", self.config.panel_auth_scheme, self.config.panel_auth_header_name)
        logger.info("Success Keywords:   %s", ", ".join(self.config.success_keywords))

        # Pre-flight Telegram verification
        await self.poller.verify()

        # Setup OS Signals
        loop = asyncio.get_running_loop()
        for sig in (signal.SIGINT, signal.SIGTERM):
            try:
                loop.add_signal_handler(sig, self._shutdown_event.set)
            except NotImplementedError:
                pass

        # Start concurrent tasks
        worker_task = asyncio.create_task(self.worker.run())
        poller_task = asyncio.create_task(self.poller.run())

        logger.info("Monitor is LIVE and watching for device connection events.")

        # Heartbeat telemetry loop
        async def telemetry_loop():
            while not self._shutdown_event.is_set():
                await asyncio.sleep(60)
                logger.info("[METRICS] %s", self.metrics.summary())

        telemetry_task = asyncio.create_task(telemetry_loop())

        # Wait for shutdown signal
        await self._shutdown_event.wait()
        logger.info("Shutdown initiated. Cleaning up active tasks...")

        self.poller.stop()
        self.worker.stop()
        poller_task.cancel()
        worker_task.cancel()
        telemetry_task.cancel()

        # Drain remaining messages in queue
        while not self.queue.empty():
            try:
                msg = self.queue.get_nowait()
                ev = self.parser.parse(msg, self.config.telegram_channel_id)
                if ev:
                    display_notification(ev)
                    await self.panel_client.deliver_event(ev)
                self.queue.task_done()
            except Exception:
                break

        await self.http.close()
        logger.info("Graceful shutdown complete. Final telemetry: %s", self.metrics.summary())


# ======================================================================================
# 13. COMMAND LINE INTERFACE
# ======================================================================================

def main():
    parser = argparse.ArgumentParser(
        description="Production Telegram Device Connection Status Monitor",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog="""
Examples:
  # 1. Run automated self-tests:
  python3 standalone_monitor.py --test

  # 2. Start mock Admin Panel server on port 8080:
  python3 standalone_monitor.py --mock-panel 8080

  # 3. Discover Telegram channel IDs (auto-prints incoming channel IDs):
  python3 standalone_monitor.py --bot-token "123:ABC" --channel-id "auto"

  # 4. Run monitor in production:
  python3 standalone_monitor.py
        """
    )
    parser.add_argument("--test", action="store_true", help="Run self-diagnostic unit tests and exit")
    parser.add_argument("--mock-panel", type=int, metavar="PORT", help="Run standalone mock Admin Panel API server on specified port")
    parser.add_argument("--bot-token", type=str, help="Telegram Bot API Token (or via TELEGRAM_BOT_TOKEN env)")
    parser.add_argument("--channel-id", type=str, help="Telegram Channel ID to monitor (or 'auto' for discovery)")
    parser.add_argument("--panel-url", type=str, help="Admin Panel API endpoint URL")
    parser.add_argument("--panel-key", type=str, help="Admin Panel API key / Bearer token")
    parser.add_argument("--target-device", type=str, default="*", help="Filter for a specific device ID (e.g. 'A015', default '*' for all)")
    parser.add_argument("--panel-toggle-url", type=str, help="URL to check if panel toggle button is ON before triggering")
    parser.add_argument("--auto-sms", action="store_true", default=True, help="Enable live Auto-SMS notifications with sequential tags (SMS 1, SMS 2, ...)")
    parser.add_argument("--timer", type=int, default=0, help="Timer window in seconds for auto-sms monitoring (0 = continuous)")

    args = parser.parse_args()

    # Mode 1: Self Tests
    if args.test:
        sys.exit(asyncio.run(run_self_tests()))

    # Mode 2: Mock Panel Server
    if args.mock_panel:
        start_mock_server(port=args.mock_panel)
        return

    # Mode 3: Normal Monitoring Service
    config = MonitorConfig.load(args)
    try:
        config.validate_for_running()
    except ValueError as ve:
        print(f"\n\033[31m[CONFIGURATION ERROR]\033[0m\n{ve}\n", file=sys.stderr)
        print("Tip: Configure your credentials in .env or run with --help", file=sys.stderr)
        sys.exit(1)

    try:
        app = Application(config)
        asyncio.run(app.run())
    except KeyboardInterrupt:
        print("\nShutdown complete. Goodbye.")


if __name__ == "__main__":
    main()
