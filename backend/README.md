# Backend

Minimal FastAPI foundation. It currently exposes only a health endpoint and intentionally has no remote-control or arbitrary-command functionality.

From the repository root:
`python -m pip install -r backend/requirements.txt`
`python -m uvicorn backend.app.main:app --reload --host 127.0.0.1 --port 8000`
