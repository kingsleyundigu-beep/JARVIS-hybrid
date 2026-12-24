from fastapi.testclient import TestClient

from backend.app.api.voice import fish_audio
from backend.app.main import app
from backend.app.services.fish_audio import FishAudioNotConfiguredError

client = TestClient(app)


def test_voice_endpoint_returns_clear_unconfigured_status(monkeypatch) -> None:
    async def not_configured(text: str) -> bytes:
        raise FishAudioNotConfiguredError("Fish Audio is not configured.")

    monkeypatch.setattr(fish_audio, "synthesize", not_configured)
    response = client.post("/api/voice/speech", json={"text": "Good morning."})
    assert response.status_code == 503
    assert "Fish Audio is not configured" in response.json()["detail"]


def test_voice_endpoint_rejects_empty_text() -> None:
    response = client.post("/api/voice/speech", json={"text": ""})
    assert response.status_code == 422


def test_voice_endpoint_rejects_oversized_text() -> None:
    response = client.post("/api/voice/speech", json={"text": "a" * 2001})
    assert response.status_code == 422
