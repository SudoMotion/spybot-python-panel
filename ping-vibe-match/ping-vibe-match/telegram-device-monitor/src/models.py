"""Data models for Telegram Device Connection Status Monitor."""

from dataclasses import dataclass, field, asdict
from datetime import datetime, timezone
from typing import Optional, Dict, Any
import json
import uuid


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
    """Represents a validated device-agent connection success event.
    
    Adheres strictly to the admin panel integration event specification.
    """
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
        """Convert to the exact payload structure required by the admin panel API.

        Format:
        {
          "event_type": "DEVICE_CONNECTION_SUCCESS",
          "device_id": "A015",
          "status": "CONNECTED",
          "message": "Device agent successfully connected",
          "timestamp": "ISO-8601",
          "event_id": "unique-event-id",
          "sms_tag": "SMS 1",
          "sms_count": 1
        }
        """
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
        """Convert entire model including internal metadata to dictionary."""
        return asdict(self)

    def to_json(self) -> str:
        """Serialize panel payload to JSON string."""
        return json.dumps(self.to_panel_payload())
