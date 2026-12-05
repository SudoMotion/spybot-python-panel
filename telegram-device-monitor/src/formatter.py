"""Formatters for visual terminal notifications and alert logging."""

from typing import Optional
from src.models import ConnectionEvent


class EventFormatter:
    """Formats connection events according to specification."""

    @staticmethod
    def format_notification(event: ConnectionEvent) -> str:
        """Generate the exact display format with optional live SMS tags:

        DEVICE CONNECTED SUCCESSFULLY [SMS 1]

        Tag: SMS 1
        Device: A015
        Status: CONNECTED
        SMS Count: 1
        Time: Current timestamp
        """
        tag_suffix = f" [{event.sms_tag}]" if event.sms_tag else ""
        lines = [f"DEVICE CONNECTED SUCCESSFULLY{tag_suffix}\n"]
        if event.sms_tag:
            lines.append(f"Tag: {event.sms_tag}")
        lines.append(f"Device: {event.device_id}")
        lines.append(f"Status: {event.status}")
        if event.sms_count is not None:
            lines.append(f"SMS Count: {event.sms_count}")
        lines.append(f"Time: {event.timestamp}")
        return "\n".join(lines)

    @staticmethod
    def format_banner(event: ConnectionEvent) -> str:
        """Format an eye-catching ANSI terminal box for CLI display."""
        border = "═" * 45
        tag_title = f" [{event.sms_tag}]" if event.sms_tag else ""
        tag_line = f"\033[1;37m║  Tag    : \033[1;33m{event.sms_tag:<32}\033[1;37m ║\033[0m\n" if event.sms_tag else ""
        count_line = f"\033[1;37m║  Count  : \033[1;33m{event.sms_count:<32}\033[1;37m ║\033[0m\n" if event.sms_count is not None else ""
        return (
            f"\n\033[1;32m╔{border}╗\033[0m\n"
            f"\033[1;32m║   ⚡ DEVICE CONNECTED{tag_title:<25} ⚡  ║\033[0m\n"
            f"\033[1;32m╠{border}╣\033[0m\n"
            f"{tag_line}"
            f"\033[1;37m║  Device : \033[1;36m{event.device_id:<32}\033[1;37m ║\033[0m\n"
            f"\033[1;37m║  Status : \033[1;32m{event.status:<32}\033[1;37m ║\033[0m\n"
            f"{count_line}"
            f"\033[1;37m║  Time   : \033[0;37m{event.timestamp:<32}\033[1;37m ║\033[0m\n"
            f"\033[1;37m║  Event  : \033[0;37m{event.event_id:<32}\033[1;37m ║\033[0m\n"
            f"\033[1;32m╚{border}╝\033[0m\n"
        )
