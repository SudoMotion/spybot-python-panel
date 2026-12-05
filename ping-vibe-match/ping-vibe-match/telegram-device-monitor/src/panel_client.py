"""Admin Panel API integration client with authentication, retries, and backoff."""

import asyncio
import logging
import random
from dataclasses import dataclass
from typing import Any, Dict, Optional, Tuple

from src.config import AppConfig
from src.http_client import AsyncHttpClient, HttpResponse
from src.models import ConnectionEvent

logger = logging.getLogger("telegram_monitor.panel")


@dataclass
class DeliveryResult:
    """Result of an event transmission attempt to the admin panel API."""
    success: bool
    status_code: Optional[int] = None
    response_body: Optional[str] = None
    attempts: int = 0
    error_message: Optional[str] = None


class AdminPanelClient:
    """Client responsible for transmitting device connection events to the authenticated admin panel API."""

    def __init__(self, config: AppConfig, http_client: Optional[AsyncHttpClient] = None):
        self.config = config
        self.http_client = http_client or AsyncHttpClient(default_timeout=config.panel_request_timeout)
        self._owns_client = http_client is None

    def _build_headers(self) -> Dict[str, str]:
        """Construct authentication and content headers for the admin panel."""
        headers = {
            "Content-Type": "application/json",
            "Accept": "application/json",
            "User-Agent": "TelegramDeviceMonitor/1.0",
        }
        # Add configured authentication header
        headers[self.config.panel_auth_header_name] = self.config.get_auth_header_value()
        return headers

    async def is_panel_toggle_active(self) -> Tuple[bool, Optional[int]]:
        """Check if panel auto-SMS/auto-trigger toggle and timer are active."""
        if not getattr(self.config, "panel_toggle_url", None):
            return True, None
        try:
            resp = await self.http_client.get(
                url=self.config.panel_toggle_url,
                headers=self._build_headers(),
                timeout=5.0
            )
            if resp.is_success:
                data = resp.json()
                if isinstance(data, dict):
                    remote_rem = None
                    for k in ("remaining_seconds", "timer_seconds", "time_left", "countdown", "duration_seconds"):
                        if k in data and isinstance(data[k], (int, float)):
                            remote_rem = int(data[k])
                            break
                    if remote_rem is not None and remote_rem <= 0:
                        return False, 0

                    for k in ("auto_sms", "autoSms", "enabled", "active", "status", "trigger"):
                        if k in data:
                            v = data[k]
                            if isinstance(v, bool):
                                return v, remote_rem
                            if isinstance(v, (int, str)):
                                is_on = str(v).lower() in ("1", "true", "on", "active", "enabled")
                                return is_on, remote_rem
            return True, None
        except Exception:
            return True, None

    async def send_connection_event(self, event: ConnectionEvent) -> DeliveryResult:
        """Send a ConnectionEvent payload to the admin panel with exponential backoff retry.

        Retries on:
        - Network timeouts
        - Connection drops / DNS failures
        - HTTP 500, 502, 503, 504 server errors

        Does NOT retry indefinitely on:
        - HTTP 400 Bad Request
        - HTTP 401 Unauthorized / 403 Forbidden (credentials misconfigured)
        - HTTP 422 Unprocessable Entity
        """
        payload = event.to_panel_payload()
        url = self.config.panel_api_url
        headers = self._build_headers()
        max_retries = max(1, self.config.panel_max_retries)

        attempt = 0
        last_error: Optional[str] = None
        last_status_code: Optional[int] = None

        while attempt < max_retries:
            attempt += 1
            try:
                logger.debug(
                    "Sending event %s for device %s to panel API (attempt %d/%d)",
                    event.event_id,
                    event.device_id,
                    attempt,
                    max_retries
                )

                response: HttpResponse = await self.http_client.post(
                    url=url,
                    json_data=payload,
                    headers=headers,
                    timeout=self.config.panel_request_timeout
                )

                last_status_code = response.status_code

                if response.is_success:
                    logger.info(
                        "Successfully delivered event %s for device %s to panel API (status %d)",
                        event.event_id,
                        event.device_id,
                        response.status_code
                    )
                    return DeliveryResult(
                        success=True,
                        status_code=response.status_code,
                        response_body=response.text[:500],
                        attempts=attempt
                    )

                # Check if error is non-retryable client error (4xx except 429)
                if 400 <= response.status_code < 500 and response.status_code != 429:
                    error_msg = f"Panel API client error: HTTP {response.status_code} - {response.text[:200]}"
                    if response.status_code in (401, 403):
                        logger.critical(
                            "Authentication failed on Admin Panel API (HTTP %d). "
                            "Check PANEL_API_KEY and PANEL_AUTH_SCHEME configuration!",
                            response.status_code
                        )
                    else:
                        logger.error(error_msg)
                    return DeliveryResult(
                        success=False,
                        status_code=response.status_code,
                        response_body=response.text[:500],
                        attempts=attempt,
                        error_message=error_msg
                    )

                # Retryable server error (5xx or 429)
                last_error = f"HTTP {response.status_code} - {response.text[:200]}"
                logger.warning(
                    "Panel API temporary failure: %s (attempt %d/%d)",
                    last_error,
                    attempt,
                    max_retries
                )

            except Exception as ex:
                last_error = f"Network/Connection error: {type(ex).__name__} - {ex}"
                logger.warning(
                    "Panel API connection failure: %s (attempt %d/%d)",
                    last_error,
                    attempt,
                    max_retries
                )

            # Apply backoff before next retry if attempts remain
            if attempt < max_retries:
                # Exponential backoff with jitter: base * 2^(attempt-1) + jitter
                backoff = min(
                    self.config.panel_retry_max_delay,
                    self.config.panel_retry_base_delay * (2 ** (attempt - 1))
                )
                jitter = random.uniform(0.1, 0.5)
                sleep_duration = backoff + jitter
                logger.info(
                    "Backing off for %.2fs before retrying event %s...",
                    sleep_duration,
                    event.event_id
                )
                await asyncio.sleep(sleep_duration)

        # Max retries exhausted
        failure_msg = f"Exhausted {max_retries} attempts delivering event {event.event_id}: {last_error}"
        logger.error(failure_msg)
        return DeliveryResult(
            success=False,
            status_code=last_status_code,
            attempts=attempt,
            error_message=failure_msg
        )

    async def close(self) -> None:
        """Close underlying HTTP client if owned."""
        if self._owns_client and self.http_client:
            await self.http_client.close()
