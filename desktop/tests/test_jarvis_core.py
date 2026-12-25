import unittest
from datetime import datetime

from desktop.jarvis_core import format_duration, local_reply, parse_timer, safe_calculate


class JarvisCoreTests(unittest.TestCase):
    def test_offline_greeting_and_help(self):
        self.assertIn("No cloud required", local_reply("hello"))
        self.assertIn("countdown timers", local_reply("help"))

    def test_time_and_date(self):
        fixed = datetime(2026, 12, 24, 18, 5)
        self.assertIn("6:05 PM", local_reply("what time is it", fixed))
        self.assertIn("Thursday, 24 December 2026", local_reply("what is today's date", fixed))
        self.assertIsNone(local_reply("what should I study today?", fixed))
        self.assertIsNone(local_reply("what time should I leave?", fixed))

    def test_safe_arithmetic(self):
        self.assertEqual(safe_calculate("2 + 3 * 4"), "14")
        self.assertIsNone(safe_calculate("__import__('os').system('whoami')"))
        self.assertIsNone(safe_calculate("1 / 0"))

    def test_timer_parser(self):
        self.assertEqual(parse_timer("set a timer for 5 minutes called tea"), (300, "tea"))
        self.assertEqual(parse_timer("start timer for 30 seconds"), (30, "Countdown"))
        self.assertEqual(parse_timer("start a countdown for 2 minutes"), (120, "Countdown"))
        self.assertIsNone(parse_timer("remind me tomorrow"))
        self.assertIsNone(parse_timer("set timer for 25 hours"))

    def test_duration(self):
        self.assertEqual(format_duration(3661), "01:01:01")


if __name__ == "__main__":
    unittest.main()
