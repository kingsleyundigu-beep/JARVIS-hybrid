import math
import struct
import unittest

from desktop.home_guardian import LoudSoundDetector


def pcm(level: int, count: int = 1600) -> bytes:
    return struct.pack("<" + "h" * count, *([level] * count))


class LoudSoundDetectorTests(unittest.TestCase):
    def test_silence_is_not_loud(self):
        self.assertLess(LoudSoundDetector.rms_dbfs(pcm(0)), -100)

    def test_quiet_frame_is_not_loud(self):
        self.assertLess(LoudSoundDetector.rms_dbfs(pcm(100)), -22)

    def test_sustained_loud_frames_trigger_once(self):
        detector = LoudSoundDetector(cooldown_seconds=10)
        loud = pcm(12000)
        events = [detector.feed(loud, now=i * 0.1) for i in range(31)]
        self.assertEqual(sum(events), 1)

    def test_cooldown_prevents_repeated_alerts(self):
        detector = LoudSoundDetector(cooldown_seconds=10)
        loud = pcm(12000)
        for i in range(31):
            detector.feed(loud, now=i * 0.1)
        events = [detector.feed(loud, now=4 + i * 0.1) for i in range(31)]
        self.assertEqual(sum(events), 0)

    def test_invalid_threshold_rejected(self):
        with self.assertRaises(ValueError):
            LoudSoundDetector(threshold_dbfs=5)


if __name__ == "__main__":
    unittest.main()
