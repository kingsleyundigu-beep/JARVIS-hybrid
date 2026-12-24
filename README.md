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
- `android/` — Android companion planning and implementation notes.
- `docs/` — architecture, roadmap and security decisions.

## Quick start (Windows / Python 3.11+)
1. Create and activate a virtual environment.
2. Install backend dependencies: `python -m pip install -r backend/requirements.txt`.
3. Copy `.env.example` to `.env` and adjust only local settings.
4. Start the API from the repository root: `python -m uvicorn backend.app.main:app --reload --host 127.0.0.1 --port 8000`.
5. Open `http://127.0.0.1:8000/api/health`.

Run tests with `python -m pytest backend/tests -q`.

## Security basics
Never commit API keys, tokens, passwords, private configuration, personal data, or local database files. The `.env` file is ignored by Git. Keep the backend bound to localhost during development. Remote phone-to-PC access will require authenticated pairing, encrypted transport, scoped permissions and explicit confirmation for consequential actions.

## Status
Foundation scaffold in progress. Voice, model integrations, Android UI, device pairing, camera/vision and Windows automation are roadmap items until implemented and tested.

See [Architecture](docs/ARCHITECTURE.md), [Roadmap](docs/ROADMAP.md), and [Security Model](docs/SECURITY_MODEL.md).
