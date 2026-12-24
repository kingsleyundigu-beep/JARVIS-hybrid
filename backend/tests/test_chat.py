from fastapi.testclient import TestClient

from backend.app.main import app

client = TestClient(app)


def test_chat_does_not_fake_a_provider_response() -> None:
    response = client.post("/api/chat", json={"message": "Hello, JARVIS"})
    assert response.status_code == 503
    assert "No AI model provider is configured" in response.json()["detail"]


def test_chat_rejects_empty_message() -> None:
    response = client.post("/api/chat", json={"message": ""})
    assert response.status_code == 422


def test_chat_rejects_oversized_message() -> None:
    response = client.post("/api/chat", json={"message": "x" * 8001})
    assert response.status_code == 422
