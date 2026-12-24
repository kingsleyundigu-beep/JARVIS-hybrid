"""Natural-language countdown timer intents for the local assistant."""
from __future__ import annotations

import re

from backend.app.services.timers import timer_store

_CREATE = re.compile(
    r"^(?:jarvis[, ]+)?(?:set|start|create)(?: me)? (?:a )?timer for "
    r"(\d{1,5})\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?)"
    r"(?:\s+(?:called|named)\s+(.+))?[.! ]*$",
    re.IGNORECASE,
)


def handle_timer_intent(message: str) -> str | None:
    text = message.strip()
    match = _CREATE.fullmatch(text)
    if match:
        amount = int(match.group(1))
        unit = match.group(2).lower()
        label = (match.group(3) or "Timer").strip()
        multiplier = 1 if unit.startswith(("second", "sec")) else 60 if unit.startswith(("minute", "min")) else 3600
        seconds = amount * multiplier
        if seconds > 86400:
            return "I can run a timer for up to 24 hours at present. Even my patience has sensible limits."
        try:
            timer = timer_store.create(seconds, label)
        except RuntimeError:
            return "My local timer slots are full. Cancel one before assigning me another."
        if seconds < 60:
            duration = f"{seconds} second" + ("" if seconds == 1 else "s")
        elif seconds % 3600 == 0:
            duration = f"{seconds // 3600} hour" + ("" if seconds == 3600 else "s")
        else:
            minutes, remainder = divmod(seconds, 60)
            duration = f"{minutes} minute" + ("" if minutes == 1 else "s")
            if remainder:
                duration += f" and {remainder} seconds"
        return f"Certainly. {label} is set for {duration}. Timer ID: {timer.timer_id}. I shall keep an eye on it."

    if text.lower() in {"list timers", "show timers", "check my timers"}:
        return "Timer status is available through the local timer endpoint. A concise timer list in chat is coming next."

    return None
