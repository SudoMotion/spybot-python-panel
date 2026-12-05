"""Unit tests for DeduplicationEngine: message dedup, device sliding window, and TTL."""

import asyncio
import unittest
from src.dedup import DeduplicationEngine


class TestDeduplicationEngine(unittest.IsolatedAsyncioTestCase):
    async def asyncSetUp(self):
        self.dedup = DeduplicationEngine(
            cache_ttl_seconds=2,
            max_cache_size=100,
            device_window_seconds=1
        )

    async def test_unique_messages_are_allowed(self):
        """Initial messages from different devices should be allowed."""
        is_dup, reason = await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=1,
            device_id="A015"
        )
        self.assertFalse(is_dup)
        self.assertEqual(reason, "")

        is_dup2, _ = await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=2,
            device_id="B020"
        )
        self.assertFalse(is_dup2)

    async def test_duplicate_message_id_is_blocked(self):
        """Re-polling the same telegram message ID must be detected as duplicate."""
        await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=10,
            device_id="A015"
        )

        is_dup, reason = await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=10,
            device_id="A015"
        )
        self.assertTrue(is_dup)
        self.assertIn("already processed", reason)

    async def test_device_sliding_window_suppresses_burst(self):
        """Rapid connection flapping from same device within window must be suppressed."""
        # First connection from A015
        is_dup1, _ = await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=20,
            device_id="A015"
        )
        self.assertFalse(is_dup1)

        # Immediate second connection from A015 in different message
        is_dup2, reason = await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=21,
            device_id="A015"
        )
        self.assertTrue(is_dup2)
        self.assertIn("throttled", reason)

    async def test_window_expiry_allows_reconnection(self):
        """After sliding window expires, subsequent connection is allowed."""
        await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=30,
            device_id="A015"
        )

        # Wait for device window (1s) to expire
        await asyncio.sleep(1.1)

        # Now new message for A015 should pass
        is_dup, _ = await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=31,
            device_id="A015"
        )
        self.assertFalse(is_dup)

    async def test_unknown_device_skips_device_window(self):
        """UNKNOWN_DEVICE messages should not throttle other UNKNOWN_DEVICE messages."""
        is_dup1, _ = await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=40,
            device_id="UNKNOWN_DEVICE"
        )
        self.assertFalse(is_dup1)

        # Next message with different ID should also be allowed
        is_dup2, _ = await self.dedup.is_duplicate(
            channel_id="-1001",
            message_id=41,
            device_id="UNKNOWN_DEVICE"
        )
        self.assertFalse(is_dup2)


    async def test_zero_window_allows_every_channel_post(self):
        """When device_window is 0, every post in the channel triggers a notification."""
        dedup_zero = DeduplicationEngine(cache_ttl_seconds=60, device_window_seconds=0)
        is_dup1, _ = await dedup_zero.is_duplicate("-1001", 101, "A015")
        self.assertFalse(is_dup1)
        # Immediate second post with new message_id must pass!
        is_dup2, _ = await dedup_zero.is_duplicate("-1001", 102, "A015")
        self.assertFalse(is_dup2)
        # Third post with new message_id must pass!
        is_dup3, _ = await dedup_zero.is_duplicate("-1001", 103, "A015")
        self.assertFalse(is_dup3)


if __name__ == "__main__":
    unittest.main()
