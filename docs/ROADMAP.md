# Roadmap

## Phase 1 — Safe foundation
- [x] Create clean hybrid repository and security baseline.
- [x] Add minimal backend health service and tests.
- [x] Add CI workflow for Python 3.11 and 3.12.
- [x] Add validated local settings and chat API boundary.
- [x] Confirm CI passes after every change.

## Phase 2 — Assistant engine (local-first)
- [x] Handle greetings, help, time, date and safe arithmetic locally without an AI provider.
- [x] Return an honest offline fallback for cloud-only questions when the provider is unavailable.
- [x] Add a process-local countdown timer API with create, poll, completion and cancellation.
- [ ] Add natural-language timer intents to chat and a user-facing timer interface.
- [ ] Expand the local intent registry with reminders and device status.
- [ ] Add local storage with user-controlled retention and deletion.
- [x] Define provider interface and orchestration boundary.
- [x] Implement OpenAI Responses API adapter with server-side credentials.
- [x] Connect J.A.R.V.I.S. personality instructions to model requests.
- [ ] Add multi-turn conversation context and persistence only after retention and deletion controls are designed.
- [ ] Add structured tool registry and permission policy.
- [ ] Add usage limits, timeout policy and cost controls.

## Phase 3 — Voice and experience
- [x] Add Fish Audio TTS configuration using the user's selected voice ID.
- [x] Add a guarded speech synthesis API route.
- [ ] Configure and test a private Fish Audio API key locally.
- [ ] Configure and test a private OpenAI API key locally.
- [ ] Add streaming speech playback and interruption.
- [ ] Add speech input (STT) and voice activity handling.
- [ ] Add offline speech recognition and system TTS fallback; Fish Audio remains an enhancement.
- [ ] Build the dark cyan holographic interface and animated visualizer.
- [ ] Test responsiveness and memory use on entry-level Android hardware.

## Phase 4 — Device companions
- [ ] Windows tray/service integration.
- [ ] Android companion app and lifecycle-safe background behavior.
- [ ] Authenticated pairing, revocation and encrypted sync.

## Phase 5 — Carefully scoped capabilities
- [ ] Opt-in camera/vision.
- [ ] Allowlisted Windows actions.
- [ ] Confirmation gates, audit events and security tests.

A phase is complete only when its code, tests and documentation are present. The current timer registry is volatile: timers are lost when the API process restarts, and clients must poll the timer endpoint for completion. It does not yet send desktop or phone notifications. Keep the API bound to 127.0.0.1 until authenticated pairing, TLS, rate limiting and threat-model review are complete. Roadmap checkboxes must not be treated as live external integrations: real API credentials and authenticated tests are still required.
