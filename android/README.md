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
- Microphone permission is requested only when voice input or the wake-word listener is enabled.
- Optional Porcupine foreground wake-word service designed to keep listening while the screen is off, with a persistent notification and a Stop control.
- A custom “Hey J.A.R.V.I.S.” .ppn wake-word model and private Picovoice AccessKey are imported/configured on-device; neither is committed to Git.
- Allow-listed phone commands: launch selected apps, adjust media volume, adjust this app's brightness, open Wi-Fi/Bluetooth settings, send media play/pause, open the dialler, and prepare an SMS draft.

## Build
Open this directory in Android Studio, or use Gradle 8.9 with JDK 17:

```sh
gradle assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions also builds and uploads this APK as the `jarvis-debug-apk` artifact.

## Connect a physical phone

The default URL `http://10.0.2.2:8000/api` is for the Android emulator. Plain HTTP phone-to-PC LAN access is intentionally disabled because the current backend has no authenticated pairing or encrypted transport. The app accepts a trusted HTTPS endpoint, or the local emulator address. Do not change the backend to listen on all network interfaces or expose it publicly. Secure phone-to-PC pairing is a required later milestone.


## Wake word setup and screen-off behaviour

The wake-word integration uses Picovoice Porcupine 4.0.2. It is opt-in and runs on-device inside an Android microphone foreground service. To enable it:

1. Create a Picovoice account and obtain your private AccessKey: https://console.picovoice.ai/
2. In the Picovoice Console, create an English custom wake-word model for **Hey J.A.R.V.I.S.** and download the Android `.ppn` file.
3. Build/install this app, press **WAKE WORD**, enter the AccessKey directly on the phone, and select the downloaded `.ppn` file when Android's file picker opens.
4. Grant microphone and notification permissions. Start the listener while J.A.R.V.I.S. is visible; Android 14+ restricts starting microphone foreground services from the background.
5. A persistent notification shows when listening is active and provides a Stop button. Tap the notification after a wake detection to open J.A.R.V.I.S. and begin speech input.

The service is designed to continue while the screen is off, but Android battery management and Samsung power-saving settings can stop long-running background work. If that happens, set J.A.R.V.I.S. to an unrestricted battery mode in Android settings. It does not auto-start at boot. The microphone is not active unless the user explicitly enables the service. The Picovoice key and model file are kept in the app's private storage; do not share the key.

## Phone command examples

- `Open WhatsApp`, `Open Chrome`, `Open YouTube`, `Open Maps`, `Open Gmail`, `Open Camera`, `Open Settings`, `Open Phone`
- `Volume up`, `Volume down`, `Mute`, `Unmute`
- `Brightness up`, `Brightness down` (changes J.A.R.V.I.S.'s own window brightness)
- `Open Wi-Fi settings`, `Open Bluetooth settings` (Android presents the system settings; the app does not silently toggle radios)
- `Play music` (sends the media play/pause key to the active player)
- `Call +2547XXXXXXXX` (opens the dialler; the user places the call)
- `Text +2547XXXXXXXX saying Hello` (opens an SMS draft; the user presses Send)

The app deliberately does not silently send messages, place calls, change protected system settings, read private notifications, or run arbitrary shell commands. More controls can be added only through Android-supported permissions and clear user confirmation.

## Voice notes
The app uses Android speech recognition for input. Local offline replies use Android system TTS; successful online AI replies request Fish Audio MP3 audio from the backend and fall back to system TTS if Fish Audio is unavailable. The backend must have a valid private `FISH_API_KEY` in its local `.env`. Never put provider API keys in the Android app.

## Security and limitations
- This is an unsigned debug APK for development/testing, not a production release.
- The backend URL can be configured, but secure device pairing, TLS, and authentication must be implemented before remote access.
- The backend must be running and reachable for cloud chat and Fish Audio. The app contains a small offline command engine for greetings, help, time/date, arithmetic and one active countdown timer.
- Do not commit signing keys, `local.properties`, API secrets or generated build outputs.
