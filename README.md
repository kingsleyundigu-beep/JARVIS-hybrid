# J.A.R.V.I.S. Hybrid
**Created by Kingsley** · Android + Windows personal assistant

J.A.R.V.I.S. is a privacy-conscious hybrid assistant designed to pair an Android companion with a Windows-based local service. The project is being built in small, testable stages; this repository is the clean foundation, not a claim that every planned feature is already implemented.

## Product direction
- Dark, futuristic interface with cyan/electric-blue visual elements.
- Text and voice interaction, with a central animated assistant visualizer.
- Android companion optimized for modest devices, including entry-level Samsung phones.
- Windows service for local capabilities, with explicit permission boundaries.
- Provider-independent intelligence layer so model services can be changed without rewriting the app.

## Repository layout
- `backend/` — Python FastAPI service and automated tests.
- `desktop/` — Windows desktop interface, offline command core and launcher.
- `android/` — Native Android companion app and build workflow.
- `docs/` — architecture, roadmap and security decisions.

## Quick start (Windows / Python 3.11+)
1. Create and activate a virtual environment.
2. Install backend dependencies: `python -m pip install -r backend/requirements.txt`.
3. Copy `.env.example` to `.env` in the repository root.
4. Open the local `.env` file and set `OPENAI_API_KEY` to your private OpenAI API key. Keep `OPENAI_MODEL=gpt-6.3-astra` unless you deliberately choose another supported model.
5. Optionally set `FISH_API_KEY` to your private Fish Audio API key. The selected voice reference is already set in `.env.example`.
6. Start the API from the repository root: `python -m uvicorn backend.app.main:app --reload --host 127.0.0.1 --port 8000`.
7. Open `http://127.0.0.1:8000/api/health`. The response reports whether each provider key is present, the selected model and voice configuration; it never returns key values.
8. Send a test request to `POST http://127.0.0.1:8000/api/chat` with JSON body `{"message":"Hello, JARVIS. Introduce yourself."}`.

Run tests with `python -m pytest backend/tests -q`.

## Windows desktop app

See [Windows Desktop](desktop/README.md). With Python 3.11+ installed, double-click `desktop/Start-JARVIS.bat`. The desktop client opens in offline mode and can connect to the local API at `http://127.0.0.1:8000/api`. A Windows CI workflow tests the client and packages a portable EXE artifact.

## Local credentials
- Create API keys in the provider's official account dashboard.
- Put secrets only in the local root `.env` file. Never paste them into chat, source code, screenshots, GitHub issues, or commits.
- If a key has ever been committed or shared, revoke it and create a replacement.
- The `.env` file is ignored by Git; `.env.example` contains placeholders only.
- A provider marked configured means a non-empty key is present. It does not prove that the key is valid, funded, or authorized; the first live request performs that check.

## Security basics
Never commit API keys, tokens, passwords, private configuration, personal data, or local database files. Keep the backend bound to localhost during development. Remote phone-to-PC access will require authenticated pairing, encrypted transport, scoped permissions and explicit confirmation for consequential actions.

## Status
The FastAPI backend, OpenAI Responses API adapter, J.A.R.V.I.S. personality prompt, Fish Audio speech route, starter Android app and Windows desktop client are implemented. Live provider authentication still requires private local credentials. Fish Audio playback is integrated into both clients with system-voice fallbacks, but still requires a live test using your private Fish Audio key. Conversation persistence, secure phone/PC pairing, camera/vision and safe Windows automation remain roadmap items until implemented and tested.

See [Architecture](docs/ARCHITECTURE.md), [Roadmap](docs/ROADMAP.md), and [Security Model](docs/SECURITY_MODEL.md).
