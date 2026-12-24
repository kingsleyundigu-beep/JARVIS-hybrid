from fastapi.testclient import TestClient

from backend.app.main import app

client = TestClient(app)


def test_health_endpoint_reports_safe_provider_status() -> None:
    response = client.get("/api/health")
    assert response.status_code == 200
    payload = response.json()
    assert payload["status"] == "ok"
    assert payload["service"] == "jarvis-hybrid"
    assert isinstance(payload["providers"]["openai"]["configured"], bool)
    assert payload["providers"]["openai"]["model"] == "gpt-6.3-astra"
    assert isinstance(payload["providers"]["fish_audio"]["configured"], bool)
    assert "api_key" not in str(payload).lower()
