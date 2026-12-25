# J.A.R.V.I.S. Android Companion

A lightweight native Android starter app for the J.A.R.V.I.S. hybrid assistant.

## Current implementation
- Dark interface with a pulsing blue mechanical-core visualizer.
- Text chat against the FastAPI backend.
- Android speech recognition for voice input (device speech service availability varies).
- Android system Text-to-Speech using British English for offline/local replies and as a fallback.
- Fish Audio MP3 playback for online AI replies through the backend, with automatic system-voice fallback.
- Independent on-device intelligence core: deterministic intent recognition, local memory, contextual memory corrections, simple task planning, and safe offline command routing.
- Private SQLite memory for facts and skill metadata; raw conversation text is not retained in the activity log.
- Persistent reminders and countdown alerts using Android alarms and notifications, with pending reminders restored after reboot.
- Offline-first routing: no backend or AI provider is contacted for unknown requests unless the user explicitly enables Online Fallback in AI & Voice Providers.
- On-device offline greetings, help, time/date, safe arithmetic and countdown timers.
- Editable backend URL, saved locally on the device.
- Microphone permission is requested only when voice input or the wake-word listener is enabled.
- Optional Porcupine foreground wake-word service designed to keep listening while the screen is off, with a persistent notification and a Stop control.
- A custom “Hey J.A.R.V.I.S.” .ppn wake-word model and private Picovoice AccessKey are imported/configured on-device; neither is committed to Git.
- Allow-listed phone commands: launch selected apps, adjust media volume, adjust this app's brightness, open Wi-Fi/Bluetooth settings, send media play/pause, open the dialler, and prepare an SMS draft.
- Opt-in WhatsApp/Gmail notification reader: keeps up to 25 recent notification previews on-device, lists them in the message centre, and can read a selected preview aloud.
- Editable reply draft starter with copy-to-clipboard and app launch; the user must paste, review and send inside WhatsApp/Gmail.

## Build
Open this directory in Android Studio, or use Gradle 8.9 with JDK 17:

```sh
gradle testDebugUnitTest assembleDebug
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

The app does not silently send messages or place calls, change protected system settings, browse full WhatsApp/Gmail history, or run arbitrary shell commands. Notification access is optional and exposes only content present in incoming notifications; Android displays a sensitive-permission warning. The app keeps up to 25 recent previews in private app storage and provides a Clear history control. Users can disable access at any time in Android settings.

## WhatsApp and Gmail message centre

1. Install the latest debug APK and open MESSAGES.
2. Choose Open settings, then enable J.A.R.V.I.S. under Android's Notification access screen. Android may show a prominent warning because this permission can expose notification content.
3. Ensure WhatsApp and Gmail notification previews are enabled in their own app settings. If notification previews are hidden, muted, or suppressed, J.A.R.V.I.S. cannot read their contents.
4. Return to J.A.R.V.I.S. and open MESSAGES to review up to 25 recent previews. Select one to read it aloud, open its app, or create a reply draft.
5. The current draft helper creates a short editable offline starter, copies it to the clipboard and opens the source app. It does not identify or reopen the exact chat/email thread and does not send anything. Paste into the correct conversation, review, and press Send yourself.

This is notification-preview access, not full mailbox/history access. Gmail API OAuth and a direct WhatsApp-supported reply integration are not implemented. Message previews are private local data; clear them from the message centre or revoke Notification access in Android settings.

## AI call receptionist status

Automatic answering with a live AI voice and transfer to the user is not implemented in this Android build. Android's public call-screening role can screen/identify calls but does not provide a normal third-party app with unrestricted cellular-call audio for an AI conversation. A real receptionist needs a supported telephony route (for example, a SIP/VoIP provider and a server-side call bridge), transparent AI disclosure, consent/recording controls where required, and a tested transfer-to-user path. Until that integration exists, J.A.R.V.I.S. will not claim to answer or transfer cellular calls.

## AI and Fish Audio provider setup

Open **AI & VOICE PROVIDERS** in the Android dashboard to see whether the
Windows backend reports OpenAI and Fish Audio as configured. The panel also
shows the configured voice reference ID. It does not collect or store API
secrets on Android.

Enter the keys on the Windows PC in the private `.env` file at the root of
the cloned `JARVIS-hybrid` repository (the same folder that contains
`backend`, `android`, and `desktop`):

```dotenv
OPENAI_API_KEY=your_openai_key
FISH_API_KEY=your_fish_audio_key
FISH_AUDIO_REFERENCE_ID=29c31f6e158c4c8f84c14f9f3d8ba008
```

Save the file and restart the backend. Never paste API keys into chat, commit
the `.env` file, or package provider keys into the APK. The Android provider
panel reads only the backend's non-secret configured/not-configured status.

## Voice notes
The app uses Android speech recognition for input. Local offline replies use Android system TTS; successful online AI replies request Fish Audio MP3 audio from the backend and fall back to system TTS if Fish Audio is unavailable. The backend must have a valid private `FISH_API_KEY` in its local `.env`. Never put provider API keys in the Android app.

## Security and limitations
- This is an unsigned debug APK for development/testing, not a production release.
- The backend URL can be configured, but secure device pairing, TLS, and authentication must be implemented before remote access.
- The backend is optional. The Android app's deterministic intelligence, memory and supported phone actions run locally. Optional online fallback and Fish Audio require the Windows backend and configured providers. Local memory is stored in app-private SQLite; uninstalling the app or clearing its app data removes that memory.
- Do not commit signing keys, `local.properties`, API secrets or generated build outputs.
