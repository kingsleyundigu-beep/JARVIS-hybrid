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
- Fish Audio speech for successful online AI replies, using the backend `/api/voice/speech` route.
- Offline Windows SAPI text-to-speech with an English (UK) voice where installed; it is the fallback when Fish Audio or the backend is unavailable.
- Local API address saved under the current Windows user's AppData folder.

## Voice and Fish Audio

The desktop client uses Fish Audio for online AI replies when the backend has a valid Fish Audio key. Windows SAPI remains the offline voice fallback. The Fish Audio reference ID is configured in the backend; the private `FISH_API_KEY` must be set in the local root `.env` and must never be placed in this app or repository. Fish Audio playback still needs a live account test.

## Home Guardian (optional)

Install its local microphone dependency:

`py -3 -m pip install -r desktop/requirements-home-guardian.txt`

Start J.A.R.V.I.S. and choose **START HOME GUARDIAN**. The app asks you to
confirm that household members and visitors have been informed. Its visible
status indicates when microphone loudness monitoring is active. Choose **STOP**
to end it. **AUTO-START: ON/OFF** controls whether J.A.R.V.I.S. opens visibly
at Windows sign-in and starts monitoring; this is off by default and requires
separate confirmation.

This first version detects sustained loud audio only. It cannot tell whether
people are arguing, understand spoken questions, or identify danger. TV,
music, appliances, and raised voices may all trigger an alert. Audio is
processed locally for loudness and is not recorded, transcribed, or uploaded.
See [Home Guardian design and limitations](../docs/HOME_GUARDIAN.md).

## Current limitations

- The CI workflow packages a portable `JARVIS.exe` artifact; it is not a signed installer.
- Complex AI requests require the local backend and valid provider credentials.
- Timer state is held in the desktop process and is lost when the app closes.
- Speech recognition depends on Windows language packs, microphone permissions and a working input device.
- No arbitrary Windows command execution, file access automation, camera access, face recognition or remote device control is enabled.
- Keep the API bound to localhost. Authenticated phone/PC pairing and TLS are not implemented.

## Tests

From the repository root:
`py -3 -m unittest discover -s desktop/tests -v`
