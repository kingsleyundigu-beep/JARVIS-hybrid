# J.A.R.V.I.S. Android Companion

A lightweight native Android starter app for the J.A.R.V.I.S. hybrid assistant.

## Current implementation
- Dark interface with a pulsing blue mechanical-core visualizer.
- Text chat against the FastAPI backend.
- Android speech recognition for voice input (device speech service availability varies).
- Android system Text-to-Speech fallback using British English where the installed voice supports it.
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
The app currently uses Android's speech recognition service for input and Android system TTS for spoken replies. Fish Audio remains configured on the backend using the selected reference voice ID, but this initial Android build does not yet stream Fish Audio speech to the phone. Never put provider API keys in the Android app.

## Security and limitations
- This is an unsigned debug APK for development/testing, not a production release.
- The backend URL can be configured, but secure device pairing, TLS, and authentication must be implemented before remote access.
- The backend must be running and reachable for cloud chat. The visualizer and basic UI work locally; the app does not yet contain the full offline command engine itself.
- Do not commit signing keys, `local.properties`, API secrets or generated build outputs.
