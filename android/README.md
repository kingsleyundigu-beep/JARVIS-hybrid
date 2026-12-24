# J.A.R.V.I.S. Android Companion

A lightweight native Android starter app for the J.A.R.V.I.S. hybrid assistant.

## Current implementation
- Dark interface with a pulsing blue mechanical-core visualizer.
- Text chat against the FastAPI backend.
- Android speech recognition for voice input (device speech service availability varies).
- Android system Text-to-Speech using British English for offline/local replies and as a fallback.
- Fish Audio MP3 playback for online AI replies through the backend, with automatic system-voice fallback.
- On-device offline greetings, help, time/date, safe arithmetic and countdown timers.
- Editable backend URL, saved locally on the device.
- Microphone permission is requested only when voice input is used.

## Build
Open this directory in Android Studio, or use Gradle 8.9 with JDK 17:

```sh
gradle assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions also builds and uploads this APK as the `jarvis-debug-apk` artifact.

## Connect a physical phone
The default URL `http://10.0.2.2:8000/api` is for the Android emulator. On a physical phone, set the backend URL in the app to the Windows computer's private LAN address, for example `http://192.168.1.66:8000/api`, only while both devices are on a trusted network. The backend must be configured to listen on a reachable LAN interface for this to work; the current secure default is localhost, so do not expose it publicly. Authenticated pairing and TLS are not implemented yet.

## Voice notes
The app uses Android speech recognition for input. Local offline replies use Android system TTS; successful online AI replies request Fish Audio MP3 audio from the backend and fall back to system TTS if Fish Audio is unavailable. The backend must have a valid private `FISH_API_KEY` in its local `.env`. Never put provider API keys in the Android app.

## Security and limitations
- This is an unsigned debug APK for development/testing, not a production release.
- The backend URL can be configured, but secure device pairing, TLS, and authentication must be implemented before remote access.
- The backend must be running and reachable for cloud chat and Fish Audio. The app contains a small offline command engine for greetings, help, time/date, arithmetic and one active countdown timer.
- Do not commit signing keys, `local.properties`, API secrets or generated build outputs.
