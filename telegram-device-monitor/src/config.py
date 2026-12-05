"""Configuration loader and validator for Telegram Device Connection Status Monitor."""

import os
import re
from dataclasses import dataclass, field
from pathlib import Path
from typing import List, Optional


def _load_dotenv_file(filepath: Path) -> None:
    """Lightweight built-in .env parser if python-dotenv is not installed."""
    if not filepath.is_file():
        return
    with open(filepath, "r", encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            if "=" in line:
                key, val = line.split("=", 1)
                key = key.strip()
                val = val.strip()
                # Remove surrounding quotes if present
                if len(val) >= 2 and (
                    (val.startswith('"') and val.endswith('"')) or
                    (val.startswith("'") and val.endswith("'"))
                ):
                    val = val[1:-1]
                # Only set if not already set in environment
                if key not in os.environ:
                    os.environ[key] = val


def load_env() -> None:
    """Load environment variables from .env file if available."""
    try:
        from dotenv import load_dotenv  # type: ignore
        load_dotenv()
    except ImportError:
        # Fallback to internal loader
        cwd_env = Path.cwd() / ".env"
        if cwd_env.exists():
            _load_dotenv_file(cwd_env)
        else:
            # Check script root directory
            root_env = Path(__file__).resolve().parent.parent / ".env"
            if root_env.exists():
                _load_dotenv_file(root_env)


def mask_secret(secret: str, show_start: int = 4, show_end: int = 4) -> str:
    """Mask a secret string for safe logging."""
    if not secret:
        return "<empty>"
    length = len(secret)
    if length <= (show_start + show_end):
        return "***"
    return f"{secret[:show_start]}...{secret[-show_end:]}"


class ConfigurationError(ValueError):
    """Raised when application configuration is missing or invalid."""
    pass


@dataclass
class AppConfig:
    """Central configuration class containing all validated settings."""

    # Telegram Bot Settings
    telegram_bot_token: str
    telegram_channel_id: str
    telegram_polling_timeout: int = 30
    telegram_reconnect_initial_delay: float = 2.0
    telegram_reconnect_max_delay: float = 60.0

    # Admin Panel API Settings
    panel_api_url: str = ""
    panel_api_key: str = ""
    panel_auth_scheme: str = "Bearer"
    panel_auth_header_name: str = "Authorization"
    panel_request_timeout: float = 10.0
    panel_max_retries: int = 4
    panel_retry_base_delay: float = 1.5
    panel_retry_max_delay: float = 30.0

    # Success Keywords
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

    # Deduplication and Queue Settings (device_window=0 ensures every channel post triggers a notification)
    dedup_cache_ttl_seconds: int = 3600
    dedup_cache_max_size: int = 10000
    dedup_device_window_seconds: int = 0
    target_device_id: str = "*"           # "*" = all devices, or specific "A015"
    panel_toggle_url: str = ""            # URL to check panel toggle button
    auto_sms_enabled: bool = True         # Auto-SMS feature mode
    auto_sms_timer_seconds: int = 0       # Timer window for auto-sms (0 = indefinite)
    telegram_notify_channel: bool = False # Send notification back to telegram channel
    event_queue_max_size: int = 1000

    # Logging Settings
    log_level: str = "INFO"
    log_format: str = "text"

    @classmethod
    def from_env(cls, env_file: Optional[Path] = None) -> "AppConfig":
        """Load and validate configuration from environment variables."""
        if env_file:
            _load_dotenv_file(env_file)
        else:
            load_env()

        bot_token = os.getenv("TELEGRAM_BOT_TOKEN", "").strip()
        channel_id = os.getenv("TELEGRAM_CHANNEL_ID", "").strip()
        panel_url = os.getenv("PANEL_API_URL", "").strip()
        panel_key = os.getenv("PANEL_API_KEY", "").strip()

        errors = []
        if not bot_token:
            errors.append("TELEGRAM_BOT_TOKEN environment variable is required.")
        elif "ABCdefGhIJKlmNoPQRsTUVwxyZ" in bot_token:
            errors.append("TELEGRAM_BOT_TOKEN contains example placeholder value.")

        if not channel_id:
            errors.append("TELEGRAM_CHANNEL_ID environment variable is required.")

        if not panel_url:
            errors.append("PANEL_API_URL environment variable is required.")
        elif not (panel_url.startswith("http://") or panel_url.startswith("https://")):
            errors.append("PANEL_API_URL must start with http:// or https://")

        if not panel_key:
            errors.append("PANEL_API_KEY environment variable is required.")
        elif "adm_sec_99a8b7c6d5e4f3a2b1c0" in panel_key:
            # Allow placeholder if running in test/mock environment, otherwise warn
            pass

        if errors:
            raise ConfigurationError("\n".join(errors))

        # Parse success keywords
        raw_keywords = os.getenv("SUCCESS_KEYWORDS", "")
        if raw_keywords.strip():
            keywords = [k.strip() for k in raw_keywords.split(",") if k.strip()]
        else:
            keywords = [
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

        # Auth Header Scheme
        auth_scheme = os.getenv("PANEL_AUTH_SCHEME", "Bearer").strip()
        auth_header_name = os.getenv("PANEL_AUTH_HEADER_NAME", "Authorization").strip()

        # Numeric and boolean conversions
        auto_sms_val = os.getenv("AUTO_SMS_ENABLED", "true").strip().lower()
        auto_sms_enabled = auto_sms_val in ("1", "true", "yes", "on", "active")
        notify_channel_val = os.getenv("TELEGRAM_NOTIFY_CHANNEL", "false").strip().lower()
        notify_channel = notify_channel_val in ("1", "true", "yes", "on")

        return cls(
            telegram_bot_token=bot_token,
            telegram_channel_id=channel_id,
            telegram_polling_timeout=int(os.getenv("TELEGRAM_POLLING_TIMEOUT", "30")),
            telegram_reconnect_initial_delay=float(os.getenv("TELEGRAM_RECONNECT_INITIAL_DELAY", "2.0")),
            telegram_reconnect_max_delay=float(os.getenv("TELEGRAM_RECONNECT_MAX_DELAY", "60.0")),
            panel_api_url=panel_url,
            panel_api_key=panel_key,
            panel_auth_scheme=auth_scheme,
            panel_auth_header_name=auth_header_name,
            panel_request_timeout=float(os.getenv("PANEL_REQUEST_TIMEOUT", "10.0")),
            panel_max_retries=int(os.getenv("PANEL_MAX_RETRIES", "4")),
            panel_retry_base_delay=float(os.getenv("PANEL_RETRY_BASE_DELAY", "1.5")),
            panel_retry_max_delay=float(os.getenv("PANEL_RETRY_MAX_DELAY", "30.0")),
            success_keywords=keywords,
            dedup_cache_ttl_seconds=int(os.getenv("DEDUP_CACHE_TTL_SECONDS", "3600")),
            dedup_cache_max_size=int(os.getenv("DEDUP_CACHE_MAX_SIZE", "10000")),
            dedup_device_window_seconds=int(os.getenv("DEDUP_DEVICE_WINDOW_SECONDS", "0")),
            target_device_id=os.getenv("TARGET_DEVICE_ID", "*").strip(),
            panel_toggle_url=os.getenv("PANEL_TOGGLE_URL", "").strip(),
            auto_sms_enabled=auto_sms_enabled,
            auto_sms_timer_seconds=int(os.getenv("AUTO_SMS_TIMER_SECONDS", "0")),
            telegram_notify_channel=notify_channel,
            event_queue_max_size=int(os.getenv("EVENT_QUEUE_MAX_SIZE", "1000")),
            log_level=os.getenv("LOG_LEVEL", "INFO").upper(),
            log_format=os.getenv("LOG_FORMAT", "text").lower(),
        )

    def get_auth_header_value(self) -> str:
        """Construct the Authorization header value according to scheme."""
        scheme = self.panel_auth_scheme.strip()
        if scheme.lower() == "bearer":
            return f"Bearer {self.panel_api_key}"
        elif scheme.lower() == "apikey":
            return f"ApiKey {self.panel_api_key}"
        elif scheme.lower() == "raw":
            return self.panel_api_key
        else:
            return f"{scheme} {self.panel_api_key}"

    def masked_bot_token(self) -> str:
        return mask_secret(self.telegram_bot_token, show_start=6, show_end=4)

    def masked_panel_key(self) -> str:
        return mask_secret(self.panel_api_key, show_start=4, show_end=4)
