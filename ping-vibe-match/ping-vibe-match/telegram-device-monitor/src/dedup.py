"""In-memory Time-To-Live (TTL) and LRU cache for duplicate event protection."""

import asyncio
import logging
import time
from collections import OrderedDict
from typing import Optional, Tuple

logger = logging.getLogger("telegram_monitor.dedup")


class DeduplicationEngine:
    """Provides high-performance deduplication for Telegram messages and device events.

    Guarantees bounded memory usage via automatic TTL expiry and LRU eviction.
    """

    def __init__(
        self,
        cache_ttl_seconds: int = 3600,
        max_cache_size: int = 10000,
        device_window_seconds: int = 60
    ):
        self.ttl = cache_ttl_seconds
        self.max_size = max_cache_size
        self.device_window = device_window_seconds

        # OrderedDict maps key -> expiry_timestamp
        self._message_cache: OrderedDict[str, float] = OrderedDict()
        self._device_cache: OrderedDict[str, float] = OrderedDict()
        self._lock = asyncio.Lock()

    def _purge_expired(self, cache: OrderedDict[str, float], now: float) -> None:
        """Evict expired entries from front of OrderedDict."""
        while cache:
            oldest_key, expiry = next(iter(cache.items()))
            if expiry <= now:
                cache.popitem(last=False)
            else:
                break

    def _enforce_max_size(self, cache: OrderedDict[str, float]) -> None:
        """Evict oldest entries if cache exceeds max allowed size."""
        while len(cache) > self.max_size:
            cache.popitem(last=False)

    async def is_duplicate(
        self,
        channel_id: str,
        message_id: Optional[int],
        device_id: str
    ) -> Tuple[bool, str]:
        """Check if an incoming message or device connection event is a duplicate.

        Returns:
            (True, reason) if duplicate, (False, "") if unique.
        """
        now = time.time()
        async with self._lock:
            # 1. Clean expired entries
            self._purge_expired(self._message_cache, now)
            self._purge_expired(self._device_cache, now)

            # 2. Check message-level duplicate (same telegram message re-polled)
            if message_id is not None:
                msg_key = f"{channel_id}:{message_id}"
                if msg_key in self._message_cache:
                    expiry = self._message_cache[msg_key]
                    if expiry > now:
                        logger.debug("Duplicate detected: telegram message %s already processed", msg_key)
                        return True, f"Telegram message {msg_key} already processed"
                    else:
                        del self._message_cache[msg_key]

            # 3. Check device-level duplicate (only if device_window > 0)
            # If device_window is 0, every post in the channel triggers a notification!
            if self.device_window > 0 and device_id and device_id != "UNKNOWN_DEVICE":
                dev_key = f"dev:{device_id}"
                if dev_key in self._device_cache:
                    dev_expiry = self._device_cache[dev_key]
                    if dev_expiry > now:
                        logger.warning(
                            "Duplicate suppressed: device %s connected within sliding window (%ds remaining)",
                            device_id,
                            int(dev_expiry - now)
                        )
                        return True, f"Device {device_id} connected recently (throttled for {self.device_window}s)"
                    else:
                        del self._device_cache[dev_key]

            # 4. Record entry in caches
            if message_id is not None:
                msg_key = f"{channel_id}:{message_id}"
                self._message_cache[msg_key] = now + self.ttl
                self._message_cache.move_to_end(msg_key)
                self._enforce_max_size(self._message_cache)

            if self.device_window > 0 and device_id and device_id != "UNKNOWN_DEVICE":
                dev_key = f"dev:{device_id}"
                self._device_cache[dev_key] = now + self.device_window
                self._device_cache.move_to_end(dev_key)
                self._enforce_max_size(self._device_cache)

            return False, ""

    async def clear(self) -> None:
        """Clear all deduplication caches (useful for testing)."""
        async with self._lock:
            self._message_cache.clear()
            self._device_cache.clear()

    @property
    def size(self) -> int:
        """Return total active cache entries."""
        return len(self._message_cache) + len(self._device_cache)
