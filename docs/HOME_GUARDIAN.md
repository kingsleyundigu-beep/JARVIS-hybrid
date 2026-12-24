# J.A.R.V.I.S. Home Guardian

## First implementation: local loud-sound alerts

Home Guardian is an optional feature in the Windows desktop app. When the user
explicitly starts it, it measures microphone loudness locally and can show an
alert after sustained loud audio. This is only an acoustic event heuristic:
raised voices, television, music, appliances, and other noises can all trigger
it. It does not detect arguments, threats, intruders, fire, or emergencies.

## Privacy guarantees

- Monitoring is opt-in and has a visible in-app status indicator.
- Household members and visitors must be informed before monitoring is enabled.
- Audio frames are processed in memory only to calculate loudness.
- No audio recording, transcription, speaker identification, cloud upload, or
  conversation history is implemented.
- The feature can be stopped from the desktop app at any time.
- No calls or messages are sent automatically.

## Requirements

Install the optional microphone dependency from the repository root:

```powershell
py -3 -m pip install -r desktop/requirements-home-guardian.txt
```

Start J.A.R.V.I.S., then use **START HOME GUARDIAN**. Windows may ask for
microphone permission. Keep the app open to retain the visible monitoring
indicator. Use **STOP HOME GUARDIAN** to stop microphone access.

## Not implemented yet

- Understanding spoken questions such as "Where is Kingsley?"
- Determining whether a loud sound is an argument or a genuine emergency.
- Phone notifications or outbound telephone calls.
- Remote monitoring from outside the home.
- Fire, smoke, water-leak, intrusion, or power sensors.
- Automatic Windows sign-in startup is optional and off by default; the app opens visibly and starts monitoring only after the user has enabled it.

These require consent-aware speech processing, reliable sensors, and secure
authenticated phone-to-PC pairing. They must not be simulated by treating a
loud sound as proof of danger.
