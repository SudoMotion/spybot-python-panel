#!/usr/bin/env python3
"""Test runner for Telegram Device Connection Status Monitor."""

import sys
import unittest
from pathlib import Path

# Add project root to path
PROJECT_ROOT = Path(__file__).resolve().parent.parent
if str(PROJECT_ROOT) not in sys.path:
    sys.path.insert(0, str(PROJECT_ROOT))


def run_all_tests():
    """Discover and execute all test suites."""
    print("=" * 70)
    print("RUNNING TELEGRAM DEVICE CONNECTION STATUS MONITOR TEST SUITE")
    print("=" * 70)

    loader = unittest.TestLoader()
    suite = loader.discover(start_dir=str(Path(__file__).parent), pattern="test_*.py")

    runner = unittest.TextTestRunner(verbosity=2)
    result = runner.run(suite)

    if result.wasSuccessful():
        print("\n" + "=" * 70)
        print("ALL TESTS PASSED SUCCESSFULLY (100% OK)")
        print("=" * 70)
        return 0
    else:
        print("\n" + "=" * 70)
        print("TEST SUITE FAILED!")
        print("=" * 70)
        return 1


if __name__ == "__main__":
    sys.exit(run_all_tests())
