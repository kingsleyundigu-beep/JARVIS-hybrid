from datetime import datetime, timezone

from backend.app.services.local_commands import handle_local_command


def test_time_command_is_local_and_deterministic() -> None:
    fixed = datetime(2026, 12, 24, 15, 5, tzinfo=timezone.utc)
    assert handle_local_command("what time is it", fixed) == "It is 03:05 PM."


def test_date_command_is_local_and_deterministic() -> None:
    fixed = datetime(2026, 12, 24, 15, 5, tzinfo=timezone.utc)
    assert handle_local_command("what is the date", fixed) == "Today is Thursday, 24 December 2026."


def test_basic_arithmetic_is_supported() -> None:
    assert handle_local_command("calculate 12 * (3 + 2)") == "The answer is 60."


def test_unsafe_expression_is_not_executed() -> None:
    reply = handle_local_command("calculate __import__('os').system('whoami')")
    assert reply == "I can calculate basic arithmetic offline. Please check that expression."


def test_non_local_request_is_delegated() -> None:
    assert handle_local_command("Explain black holes") is None
