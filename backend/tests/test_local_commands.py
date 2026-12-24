from datetime import datetime, timezone

from backend.app.services.local_commands import handle_local_command


def test_time_command_is_local_and_deterministic() -> None:
    fixed = datetime(2026, 12, 24, 15, 5, tzinfo=timezone.utc)
    reply = handle_local_command("what time is it", fixed)
    assert reply.startswith("It is 3:05 PM.")
    assert "committee of servers" in reply


def test_date_command_is_local_and_deterministic() -> None:
    fixed = datetime(2026, 12, 24, 15, 5, tzinfo=timezone.utc)
    reply = handle_local_command("what is the date", fixed)
    assert reply.startswith("Today is Thursday, 24 December 2026.")
    assert "excellent decisions" in reply


def test_basic_arithmetic_is_supported_with_personality() -> None:
    reply = handle_local_command("calculate 12 * (3 + 2)")
    assert reply == "The answer is 60. Happily, numbers remain cooperative."


def test_unsafe_expression_is_not_executed() -> None:
    reply = handle_local_command("calculate __import__('os').system('whoami')")
    assert "ambitions beyond its qualifications" in reply


def test_greeting_has_offline_personality() -> None:
    reply = handle_local_command("Hello, JARVIS")
    assert "No cloud required" in reply


def test_help_explains_offline_capabilities_with_wit() -> None:
    reply = handle_local_command("help")
    assert "not clairvoyant" in reply


def test_non_local_request_is_delegated() -> None:
    assert handle_local_command("Explain black holes") is None
