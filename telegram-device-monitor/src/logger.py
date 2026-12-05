"""Structured logging configuration with credential sanitization."""

import json
import logging
import sys
from datetime import datetime, timezone
from typing import Optional


class SensitiveFilter(logging.Filter):
    """Logging filter that scrubs sensitive credentials from log records."""

    def __init__(self, secrets_to_mask: Optional[list] = None):
        super().__init__()
        self.secrets_to_mask = [s for s in (secrets_to_mask or []) if s and len(s) > 4]

    def filter(self, record: logging.LogRecord) -> bool:
        if isinstance(record.msg, str):
            for secret in self.secrets_to_mask:
                if secret in record.msg:
                    record.msg = record.msg.replace(secret, "[REDACTED]")
        if record.args:
            if isinstance(record.args, dict):
                clean_args = {}
                for k, v in record.args.items():
                    val_str = str(v)
                    for secret in self.secrets_to_mask:
                        val_str = val_str.replace(secret, "[REDACTED]")
                    clean_args[k] = val_str
                record.args = clean_args
            elif isinstance(record.args, tuple):
                clean_args = []
                for v in record.args:
                    val_str = str(v)
                    for secret in self.secrets_to_mask:
                        val_str = val_str.replace(secret, "[REDACTED]")
                    clean_args.append(val_str)
                record.args = tuple(clean_args)
        return True


class JsonLogFormatter(logging.Formatter):
    """Formats log records as single-line JSON objects."""

    def format(self, record: logging.LogRecord) -> str:
        log_entry = {
            "timestamp": datetime.now(timezone.utc).isoformat(),
            "level": record.levelname,
            "logger": record.name,
            "message": record.getMessage(),
            "module": record.module,
            "function": record.funcName,
            "line": record.lineno,
        }
        if record.exc_info:
            log_entry["exception"] = self.formatException(record.exc_info)
        # Extra contextual fields
        for key, val in record.__dict__.items():
            if key not in (
                "args", "asctime", "created", "exc_info", "exc_text", "filename",
                "funcName", "id", "levelname", "levelno", "lineno", "module",
                "msecs", "message", "msg", "name", "pathname", "process",
                "processName", "relativeCreated", "stack_info", "thread",
                "threadName"
            ):
                log_entry[key] = val
        return json.dumps(log_entry, default=str)


class ColoredTextFormatter(logging.Formatter):
    """Human-readable text formatter with ANSI colors."""

    COLORS = {
        "DEBUG": "\033[36m",     # Cyan
        "INFO": "\033[32m",      # Green
        "WARNING": "\033[33m",   # Yellow
        "ERROR": "\033[31m",     # Red
        "CRITICAL": "\033[41m\033[37m",  # Red background
    }
    RESET = "\033[0m"

    def format(self, record: logging.LogRecord) -> str:
        color = self.COLORS.get(record.levelname, self.RESET)
        timestamp = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")
        prefix = f"{color}[{timestamp}] [{record.levelname:<8}] [{record.name}]{self.RESET}"
        msg = record.getMessage()
        if record.exc_info:
            msg += "\n" + self.formatException(record.exc_info)
        return f"{prefix} {msg}"


def setup_logger(
    name: str = "telegram_monitor",
    level: str = "INFO",
    log_format: str = "text",
    secrets_to_mask: Optional[list] = None
) -> logging.Logger:
    """Configure and return the root application logger."""
    logger = logging.getLogger(name)
    logger.setLevel(getattr(logging, level.upper(), logging.INFO))
    logger.handlers.clear()

    handler = logging.StreamHandler(sys.stdout)
    if log_format.lower() == "json":
        handler.setFormatter(JsonLogFormatter())
    else:
        handler.setFormatter(ColoredTextFormatter())

    if secrets_to_mask:
        handler.addFilter(SensitiveFilter(secrets_to_mask))

    logger.addHandler(handler)
    logger.propagate = False
    return logger
