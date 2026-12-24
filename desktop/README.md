# J.A.R.V.I.S. Windows Desktop

The first native Windows desktop client is a lightweight Python/Tkinter app. It has no third-party GUI dependency and is designed to run on Windows 10/11 with Python 3.11+.

## Start the desktop app

1. Install Python 3.11 or newer and select **Add Python to PATH**.
2. Double-click `Start-JARVIS.bat` inside this folder, or run from the repository root:
   `py -3 desktop/jarvis_desktop.py`
3. The desktop UI opens in local mode immediately.
4. To enable cloud-enhanced answers, start the local API from the repository root:
   `py -3 -m uvicorn backend.app.main:app --host 127.0.0.1 --port 8000`
5. Select **CHECK CONNECTION**. The client uses `http://127.0.0.1:8000/api` by default.

Install backend dependencies only if you want the API and provider features:
`py -3 -m pip install -r backend/requirements.txt`

## Included in this desktop foundation

- Dark Windows interface, animated blue mechanical AI core, transcript and chat input.
- Local-first greetings, help, time, date, safe arithmetic and countdown timers.
- Online AI requests through the local FastAPI backend; a clear offline fallback if it is unavailable.
- Windows Speech Recognition through the installed Windows speech engine (MIC button).
- Offline Windows SAPI text-to-speech with an English (UK) voice where installed.
- Local API address saved under the current Windows user's AppData folder.

## Voice and Fish Audio

The desktop client currently uses Windows speech recognition and Windows SAPI for its offline voice path. The Fish Audio reference ID remains configured in the backend. Fish Audio speech is **not yet played by this desktop client**; that requires a tested audio playback dependency and backend integration. The Fish Audio API key must stay in the local root `.env`, never in this app or repository.

## Current limitations

- This is a Python desktop application, not yet a packaged installer or standalone EXE.
- Complex AI requests require the local backend and valid provider credentials.
- Timer state is held in the desktop process and is lost when the app closes.
- Speech recognition depends on Windows language packs, microphone permissions and a working input device.
- No arbitrary Windows command execution, file access automation, camera access, face recognition or remote device control is enabled.
- Keep the API bound to localhost. Authenticated phone/PC pairing and TLS are not implemented.

## Tests

From the repository root:
`py -3 -m unittest discover -s desktop/tests -v`
