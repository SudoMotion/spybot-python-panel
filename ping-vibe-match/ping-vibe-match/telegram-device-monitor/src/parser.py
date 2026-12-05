"""Message parser and connection event detection engine."""

import json
import logging
import re
import uuid
from datetime import datetime, timezone
from typing import List, Optional, Tuple, Any, Dict
from src.models import ConnectionEvent, TelegramMessage

logger = logging.getLogger("telegram_monitor.parser")


class MessageParser:
    """Parses incoming Telegram messages, matches connection events,

    and extracts device identifiers safely.
    """

    RESERVED_WORDS = {
        "successful", "connected", "true", "yes", "online", "agent", "device",
        "connection", "binding", "module", "status", "event", "is", "for",
        "to", "at", "on", "null", "none", "ok", "fail", "failed"
    }

    # Comprehensive set of device identifier extraction regex patterns in priority order
    DEVICE_PATTERNS = [
        # Explicit Key-Value formats (e.g., "Device: A015", "Device ID: A015", "device_id: A015", "terminal_id: T-4401")
        re.compile(
            r"(?:device|agent|client|node|terminal|dev|host)[\s_\-]*(?:id|code|identifier|name|num|number)?\s*[:=]\s*['\"]?([A-Za-z0-9_\-\.:#]+)['\"]?",
            re.IGNORECASE,
        ),
        # Hyphen separated key-value: "Device - A015", "Device ID - DEV-99"
        re.compile(
            r"(?:device|agent|client|node|terminal|host)[\s_\-]*(?:id|code|identifier|name)?\s+-\s+['\"]?([A-Za-z0-9_\-\.:#]+)['\"]?",
            re.IGNORECASE,
        ),
        # Prepositional statements: "Binding Successful for device A015", "Connected to device A015"
        re.compile(
            r"(?:for|to|on)\s+(?:device|agent|terminal|node)\s+['\"]?([A-Za-z0-9_\-\.:#]+)['\"]?",
            re.IGNORECASE,
        ),
        # Bracketed formats: "[A015] Binding Successful" or "Binding Successful [A015]"
        re.compile(
            r"\[([A-Za-z0-9_\-\.:#]{2,32})\]\s*(?:Binding Successful|Successfully Connected|Module Connected|Agent Connection Successful)",
            re.IGNORECASE,
        ),
        re.compile(
            r"(?:Binding Successful|Successfully Connected|Module Connected|Agent Connection Successful)\s*\[([A-Za-z0-9_\-\.:#]{2,32})\]",
            re.IGNORECASE,
        ),
        # Standalone device code after keyword: "Module Connected: A015"
        re.compile(
            r"(?:Binding Successful|Successfully Connected|Module Connected|Agent Connection Successful)\s*[:\-]\s*['\"]?([A-Za-z0-9_\-\.:#]+)['\"]?",
            re.IGNORECASE,
        ),
        # Inline statements: "Device A015 successfully connected", "Agent A015 connected" (negative lookahead for 'connection')
        re.compile(
            r"(?:device|agent|terminal|node)\s+(?!(?:connection|status|is|was|has)\b)([A-Za-z0-9_\-\.:#]{2,32})\s+(?:is\s+)?(?:connected|bound|online|successful)",
            re.IGNORECASE,
        ),
        # SMS format patterns: "SMS Sent for device A015", "Auto SMS: A015", "SMS Delivered -> DEV-99"
        re.compile(
            r"(?:sms|auto[\s\-_]?sms).*?(?:device|agent|dev)[\s_\-:]+['\"`]?([A-Za-z0-9_\-\.:#]{2,32})['\"`]?",
            re.IGNORECASE,
        ),
        re.compile(
            r"\[([A-Za-z0-9_\-\.:#]{2,32})\].*?(?:sms|auto[\s\-_]?sms)",
            re.IGNORECASE,
        ),
        re.compile(
            r"(?:sms|auto[\s\-_]?sms).*?\[([A-Za-z0-9_\-\.:#]{2,32})\]",
            re.IGNORECASE,
        ),
    ]

    SMS_TAG_PATTERN = re.compile(r"\b(?:SMS|AUTO[\s_\-]?SMS)[\s#:]*(\d+)\b", re.IGNORECASE)

    DEFAULT_KEYWORDS = [
        "Binding Successful",
        "Successfully Connected",
        "Module Connected",
        "Agent Connection Successful",
        "SMS Sent",
        "Auto SMS",
        "Auto-SMS",
        "Send SMS",
        "SMS Delivered",
        "SMS Success",
        "SMS Dispatch",
    ]

    def __init__(self, success_keywords: Optional[List[str]] = None):
        keywords = success_keywords or self.DEFAULT_KEYWORDS
        # Compile keywords into a regex pattern with case-insensitive matching
        self.success_keywords = [k.strip() for k in keywords if k.strip()]
        escaped_keywords = [re.escape(k) for k in self.success_keywords]
        # Pattern matches any of the keywords anywhere in the text
        self.keyword_regex = re.compile(
            r"(?:" + "|".join(escaped_keywords) + r")",
            re.IGNORECASE
        )
        logger.debug(
            "MessageParser initialized with %d keywords: %s",
            len(self.success_keywords),
            self.success_keywords
        )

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
        """Check if message text contains any configured connection success keyword.

        Returns (is_match, matched_keyword).
        """
        if not text or not isinstance(text, str):
            return False, None

        match = self.keyword_regex.search(text)
        if match:
            return True, match.group(0)
        return False, None

    def _extract_from_json(self, text: str) -> Optional[str]:
        """Attempt to extract device identifier if message contains JSON."""
        # Quick pre-check for JSON-like curly braces
        if "{" in text and "}" in text:
            try:
                # Find outermost JSON object
                start = text.find("{")
                end = text.rfind("}") + 1
                json_str = text[start:end]
                data = json.loads(json_str)
                if isinstance(data, dict):
                    for key in ("device_id", "deviceId", "device", "agent_id", "agentId", "agent", "id", "client_id"):
                        val = data.get(key)
                        if val and isinstance(val, (str, int)):
                            return str(val).strip()
            except (json.JSONDecodeError, ValueError):
                pass
        return None

    def extract_device_id(self, text: str) -> str:
        """Extract device identifier from message text using multiple heuristics.

        Returns extracted device ID or 'UNKNOWN_DEVICE' fallback.
        """
        if not text:
            return "UNKNOWN_DEVICE"

        # 1. Check for JSON structure
        json_device_id = self._extract_from_json(text)
        if json_device_id:
            return json_device_id

        # 2. Check regex patterns in priority order
        for pattern in self.DEVICE_PATTERNS:
            match = pattern.search(text)
            if match:
                device_id = match.group(1).strip()
                # Clean up any trailing punctuation (e.g., period, comma at end of sentence)
                device_id = device_id.rstrip(".,;:!?'\"")
                if device_id and device_id.lower() not in self.RESERVED_WORDS:
                    return device_id

        # 3. Check for secondary pattern: alphanumeric tokens like "A015" or "DEV-102"
        # Look for tokens with letters + digits (e.g., A015, D1234, DEV99)
        token_match = re.search(r"\b([A-Za-z]{1,4}\d{2,6})\b", text)
        if token_match:
            return token_match.group(1).strip()

        # 4. Fallback if message has connection event but lacks recognizable device ID
        return "UNKNOWN_DEVICE"

    def parse_message(
        self,
        message: TelegramMessage,
        authorized_channel_id: Optional[str] = None
    ) -> Optional[ConnectionEvent]:
        """Parse incoming message and produce a ConnectionEvent if valid.

        Returns None if:
        - Message is from an unauthorized channel
        - Message does not match connection success criteria
        - Message is malformed
        """
        try:
            # 1. Authorize Channel ID if specified
            if authorized_channel_id:
                auth_str = str(authorized_channel_id).strip().lower()
                msg_chat_id = str(message.chat_id).strip().lower()
                msg_chat_user = (message.chat_username or "").strip().lower()

                # Match numeric ID or username (with or without @)
                is_authorized = (
                    msg_chat_id == auth_str or
                    (auth_str.startswith("@") and msg_chat_user == auth_str[1:]) or
                    (not auth_str.startswith("@") and msg_chat_user == auth_str) or
                    # Handle integer normalization (e.g. -100123 vs 123)
                    (msg_chat_id.replace("-100", "") == auth_str.replace("-100", ""))
                )

                if not is_authorized:
                    logger.debug(
                        "Ignoring message %s from unauthorized chat_id=%s (authorized=%s)",
                        message.message_id,
                        message.chat_id,
                        authorized_channel_id
                    )
                    return None

            # 2. Check text presence
            text = (message.text or "").strip()
            if not text:
                return None

            # 3. Match connection success keywords
            is_match, matched_keyword = self.is_connection_success(text)
            if not is_match:
                # Unrelated message, safely ignore
                logger.debug("Message %s ignored: no connection keywords matched", message.message_id)
                return None

            # 4. Extract device identifier & optional SMS tag
            device_id = self.extract_device_id(text)
            sms_tag, sms_count = self.extract_sms_tag(text)

            # 5. Build standardized ConnectionEvent
            now_iso = datetime.now(timezone.utc).isoformat()
            msg_desc = "Device agent successfully connected"
            if sms_tag:
                msg_desc += f" [{sms_tag}]"

            event = ConnectionEvent(
                device_id=device_id,
                event_type="DEVICE_CONNECTION_SUCCESS",
                status="CONNECTED",
                message=msg_desc,
                timestamp=now_iso,
                event_id=str(uuid.uuid4()),
                source_channel=str(message.chat_id),
                detection_keyword=matched_keyword or "Unknown",
                raw_message_id=message.message_id,
                sms_tag=sms_tag,
                sms_count=sms_count,
            )

            logger.info(
                "Detected device connection event: device_id=%s keyword='%s' event_id=%s",
                device_id,
                matched_keyword,
                event.event_id
            )
            return event

        except Exception as e:
            logger.error(
                "Error safely parsing message_id=%s: %s",
                getattr(message, "message_id", "unknown"),
                e,
                exc_info=True
            )
            return None
