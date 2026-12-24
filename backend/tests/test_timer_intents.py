from backend.app.services.timer_intents import handle_timer_intent
from backend.app.services.timers import timer_store


def test_natural_language_timer_is_created_locally() -> None:
    reply = handle_timer_intent("Jarvis, set a timer for 5 minutes called tea")
    assert reply is not None
    assert "tea is set for 5 minutes" in reply
    timer_id = reply.split("Timer ID: ", 1)[1].split(".", 1)[0]
    result = timer_store.get(timer_id)
    assert result is not None
    assert result[0].duration_seconds == 300


def test_timer_intent_rejects_over_24_hours() -> None:
    reply = handle_timer_intent("set a timer for 25 hours")
    assert reply is not None
    assert "up to 24 hours" in reply


def test_unmatched_request_is_not_consumed() -> None:
    assert handle_timer_intent("remind me to call mum tomorrow") is None
