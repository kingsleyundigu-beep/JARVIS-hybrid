import pytest

from backend.app.config import Settings


def test_settings_use_safe_local_defaults(monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.delenv("JARVIS_HOST", raising=False)
    monkeypatch.delenv("JARVIS_PORT", raising=False)
    settings = Settings.from_environment()
    assert settings.host == "127.0.0.1"
    assert settings.port == 8000


def test_settings_reject_invalid_port(monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.setenv("JARVIS_PORT", "not-a-number")
    with pytest.raises(ValueError, match="JARVIS_PORT must be an integer"):
        Settings.from_environment()


def test_settings_reject_out_of_range_port(monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.setenv("JARVIS_PORT", "70000")
    with pytest.raises(ValueError, match="between 1 and 65535"):
        Settings.from_environment()
