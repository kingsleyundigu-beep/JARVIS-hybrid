import time

from fastapi.testclient import TestClient

from backend.app.main import app

client = TestClient(app)


def test_timer_can_be_created_polled_and_cancelled() -> None:
    created = client.post(
        "/api/timers",
        json={"duration_seconds": 30, "label": "Tea"},
    )
    assert created.status_code == 201
    payload = created.json()
    assert payload["label"] == "Tea"
    assert payload["status"] == "running"
    assert 1 <= payload["remaining_seconds"] <= 30

    polled = client.get(f"/api/timers/{payload['timer_id']}")
    assert polled.status_code == 200
    assert polled.json()["status"] == "running"

    cancelled = client.delete(f"/api/timers/{payload['timer_id']}")
    assert cancelled.status_code == 204
    assert client.get(f"/api/timers/{payload['timer_id']}").json()["status"] == "cancelled"


def test_timer_reports_completion() -> None:
    created = client.post("/api/timers", json={"duration_seconds": 1})
    timer_id = created.json()["timer_id"]
    time.sleep(1.05)
    result = client.get(f"/api/timers/{timer_id}")
    assert result.status_code == 200
    assert result.json()["status"] == "completed"
    assert result.json()["remaining_seconds"] == 0


def test_timer_rejects_invalid_duration() -> None:
    assert client.post("/api/timers", json={"duration_seconds": 0}).status_code == 422
    assert client.post("/api/timers", json={"duration_seconds": 86401}).status_code == 422
