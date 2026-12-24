from fastapi.testclient import TestClient

from backend.app.main import app

client = TestClient(app)


def test_basic_greeting_works_without_ai_provider() -> None:
    response = client.post("/api/chat", json={"message": "Hello, JARVIS"})
    assert response.status_code == 200
    assert response.json()["status"] == "local"
    assert "local systems are online" in response.json()["message"]


def test_unknown_request_gets_honest_offline_fallback() -> None:
    response = client.post("/api/chat", json={"message": "Explain quantum entanglement"})
    assert response.status_code == 200
    assert response.json()["status"] == "local_fallback"
    assert "AI service is currently offline" in response.json()["message"]


def test_chat_rejects_empty_message() -> None:
    response = client.post("/api/chat", json={"message": ""})
    assert response.status_code == 422


def test_chat_rejects_oversized_message() -> None:
    response = client.post("/api/chat", json={"message": "x" * 8001})
    assert response.status_code == 422
