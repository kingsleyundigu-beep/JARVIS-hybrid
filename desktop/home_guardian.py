"""Privacy-first, local-only Home Guardian acoustic event detector.

It measures short audio-frame loudness only. It never stores, transcribes,
streams, or uploads microphone audio and cannot determine whether people are
arguing or what anyone said.
"""
from __future__ import annotations

import math
import struct
import threading
import time
from collections import deque
from typing import Callable


class LoudSoundDetector:
    """Detect sustained high audio energy from int16 PCM frames."""

    def __init__(
        self,
        threshold_dbfs: float = -22.0,
        window_seconds: float = 5.0,
        required_seconds: float = 3.0,
        cooldown_seconds: float = 120.0,
    ):
        if not -90.0 <= threshold_dbfs <= 0.0:
            raise ValueError("threshold_dbfs must be between -90 and 0")
        if window_seconds <= 0 or not 0 < required_seconds <= window_seconds:
            raise ValueError("Invalid detection window")
        self.threshold_dbfs = threshold_dbfs
        self.window_seconds = window_seconds
        self.required_seconds = required_seconds
        self.cooldown_seconds = cooldown_seconds
        self._samples: deque[tuple[float, bool]] = deque()
        self._last_event = float("-inf")

    @staticmethod
    def rms_dbfs(pcm_bytes: bytes) -> float:
        """Calculate loudness from int16 PCM without retaining the samples."""
        usable = len(pcm_bytes) - (len(pcm_bytes) % 2)
        if usable <= 0:
            return -120.0
        count = usable // 2
        values = struct.unpack("<" + "h" * count, pcm_bytes[:usable])
        mean_square = sum(value * value for value in values) / count
        if mean_square <= 0:
            return -120.0
        return 20.0 * math.log10(math.sqrt(mean_square) / 32768.0)

    def feed(self, pcm_bytes: bytes, now: float | None = None) -> bool:
        """Return True once per cooldown after sustained loud frames."""
        current = time.monotonic() if now is None else now
        loud = self.rms_dbfs(pcm_bytes) >= self.threshold_dbfs
        self._samples.append((current, loud))
        cutoff = current - self.window_seconds
        while self._samples and self._samples[0][0] < cutoff:
            self._samples.popleft()
        loud_seconds = sum(1 for _, is_loud in self._samples if is_loud) * 0.1
        if loud_seconds >= self.required_seconds and current - self._last_event >= self.cooldown_seconds:
            self._last_event = current
            self._samples.clear()
            return True
        return False


class HomeGuardian:
    """Optional sound-level monitor. Audio frames are discarded after analysis."""

    def __init__(self, on_event: Callable[[str], None], on_status: Callable[[str], None]):
        self.on_event = on_event
        self.on_status = on_status
        self._stream = None
        self._lock = threading.Lock()
        self._running = False
        self._detector = LoudSoundDetector()

    @property
    def running(self) -> bool:
        return self._running

    def start(self) -> None:
        with self._lock:
            if self._running:
                return
            try:
                import sounddevice as sd
                sd.check_input_settings(device=None, channels=1, dtype="int16", samplerate=16000)
                self._detector = LoudSoundDetector()
                self._stream = sd.RawInputStream(
                    samplerate=16000,
                    blocksize=1600,
                    device=None,
                    channels=1,
                    dtype="int16",
                    callback=self._audio_callback,
                )
                self._stream.start()
                self._running = True
            except ImportError as exc:
                self.on_status("Home Guardian needs the optional sounddevice package.")
                raise RuntimeError("Install desktop/requirements-home-guardian.txt") from exc
            except Exception as exc:
                self._stream = None
                self._running = False
                self.on_status("Microphone unavailable. Check Windows microphone permissions.")
                raise RuntimeError("Could not start Home Guardian microphone monitoring") from exc
        self.on_status("MONITORING • LOCAL AUDIO LEVELS ONLY")

    def _audio_callback(self, indata, frames, time_info, status) -> None:
        if status:
            self.on_status("Microphone input warning; monitoring may be interrupted.")
        # indata is used only for this calculation and is never copied or saved.
        if self._detector.feed(bytes(indata)):
            self.on_event(
                "Home Guardian detected a sustained loud sound. "
                "This may be raised voices, television, music, or another loud noise; "
                "it cannot determine what happened. Please check in."
            )

    def stop(self) -> None:
        with self._lock:
            stream, self._stream = self._stream, None
            self._running = False
        if stream is not None:
            try:
                stream.stop()
            finally:
                stream.close()
        self.on_status("HOME GUARDIAN OFF")
