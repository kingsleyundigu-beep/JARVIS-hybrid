"""Process-local countdown timers. Timers intentionally do not survive API restarts."""
from __future__ import annotations

from dataclasses import dataclass
from time import monotonic
from uuid import uuid4
from collections.abc import Callable


@dataclass
class Timer:
    timer_id: str
    label: str
    duration_seconds: int
    deadline: float
    cancelled: bool = False


class TimerStore:
    """Small volatile timer registry; callers can poll for completion."""

    def __init__(self, clock: Callable[[], float] = monotonic, max_timers: int = 100):
        self._clock = clock
        self._max_timers = max_timers
        self._timers: dict[str, Timer] = {}

    def create(self, duration_seconds: int, label: str = "Timer") -> Timer:
        if not 1 <= duration_seconds <= 86400:
            raise ValueError("Timer duration must be between 1 and 86400 seconds.")
        self._remove_completed()
        if len(self._timers) >= self._max_timers:
            raise RuntimeError("The local timer limit has been reached. Cancel an existing timer first.")
        timer = Timer(
            timer_id=str(uuid4()),
            label=label.strip() or "Timer",
            duration_seconds=duration_seconds,
            deadline=self._clock() + duration_seconds,
        )
        self._timers[timer.timer_id] = timer
        return timer

    def get(self, timer_id: str) -> tuple[Timer, str, int] | None:
        timer = self._timers.get(timer_id)
        if timer is None:
            return None
        if timer.cancelled:
            status = "cancelled"
            remaining = 0
        else:
            remaining = max(0, int(timer.deadline - self._clock() + 0.999))
            status = "completed" if remaining == 0 else "running"
        return timer, status, remaining

    def cancel(self, timer_id: str) -> bool:
        timer = self._timers.get(timer_id)
        if timer is None:
            return False
        timer.cancelled = True
        return True

    def _remove_completed(self) -> None:
        now = self._clock()
        expired = [
            timer_id for timer_id, timer in self._timers.items()
            if timer.cancelled or timer.deadline <= now
        ]
        for timer_id in expired:
            self._timers.pop(timer_id, None)


timer_store = TimerStore()
