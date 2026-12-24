# Roadmap

## Phase 1 — Safe foundation
- [x] Clean hybrid repository and security baseline.
- [x] FastAPI health and chat API with automated tests.
- [x] Python CI for supported versions.
- [x] Validated local settings and server-side provider credentials.
- [x] OpenAI Responses API adapter and canonical J.A.R.V.I.S. personality prompt.

## Phase 2 — Local-first assistant engine
- [x] Offline greetings, help, time, date and safe arithmetic.
- [x] Honest fallback when cloud AI is unavailable.
- [x] Countdown timer API and natural-language timer creation.
- [x] Desktop offline command engine and one visible countdown timer.
- [x] Android on-device offline command engine and one active countdown timer.
- [ ] Timer list, multiple named timers in each client, and desktop/Android notifications.
- [ ] Local storage with user-controlled retention, export and deletion.
- [ ] Multi-turn conversation context after retention and deletion controls are designed.
- [ ] Structured tool registry, permission policy, usage limits and cost controls.

## Phase 3 — Voice and experience
- [x] Fish Audio TTS backend route and selected voice reference ID.
- [x] Fish Audio playback path in Android and Windows clients for online AI replies.
- [x] Android system TTS and Windows SAPI fallback for offline replies or unavailable Fish Audio.
- [x] Android speech-recognition input and Windows speech-recognition input.
- [x] Dark cyan interface and animated visualizer on both clients.
- [ ] Configure and live-test the user's private Fish Audio API key.
- [ ] Configure and live-test the user's private OpenAI API key.
- [ ] Add speech streaming, interruption and robust voice activity handling.
- [ ] Test responsiveness, battery and memory use on the target Android phone.

## Phase 4 — Device companions and pairing
- [x] Windows desktop chat client with local-first operation.
- [x] Android companion app with local-first operation.
- [x] CI packaging for a portable Windows executable and Android debug APK.
- [ ] Authenticated phone-to-PC pairing, device revocation and encrypted transport.
- [ ] Lifecycle-safe background service and cross-device sync.
- [ ] Production signing, installer/release process and update channel.

## Phase 5 — Carefully scoped capabilities
- [x] Android opt-in WhatsApp/Gmail notification-preview reader with a 25-item local history and explicit read-aloud action.
- [x] Editable offline reply starter with copy-to-clipboard; user must paste, review and send in the original app.
- [ ] AI-generated message drafts with explicit per-message user initiation, privacy disclosure and review/approval before sending.
- [ ] Gmail API OAuth integration for richer email access, with scoped read/draft permissions.
- [ ] WhatsApp-supported reply integration; no unofficial scraping or automated sending.
- [ ] Wi-Fi-only app-to-app internet calling using a non-phone-number J.A.R.V.I.S. contact ID; keep the personal Safaricom number and SIM unchanged. See `docs/INTERNET_CALLING.md`.
- [ ] Secure signalling, WebRTC audio, incoming-call notifications, AI receptionist greeting/message-taking, and explicit warm transfer to the user's app; no paid telephony or call forwarding by default.
- [ ] Verify legal consent, recording notices, data retention and emergency-call behaviour before enabling call automation.
- [ ] Opt-in camera/vision and face recognition with clear privacy controls.
- [ ] Allowlisted Windows actions only; no arbitrary shell execution.
- [ ] Confirmation gates, audit events and security tests before consequential actions.

## Release gates

A release is ready only when the latest Android and Windows builds pass, artifacts are available, offline tests pass, provider integrations are tested with the user's own credentials, and installation is verified on the target devices.

The backend must remain bound to `127.0.0.1` during development. The Android client accepts the emulator's local address or HTTPS; plain HTTP phone-to-PC LAN access is intentionally disabled. Do not expose the API publicly. Authenticated pairing, encrypted transport, rate limiting and threat-model review are required before remote device access.

Timers are currently volatile and limited to one active countdown in each client UI. Timers are lost when the client or backend process closes; durable reminders and OS notifications are not implemented. Fish Audio and OpenAI credentials are private user-owned credentials: a configured flag only means a non-empty key exists, not that authentication, permissions, credits or billing have been verified.
