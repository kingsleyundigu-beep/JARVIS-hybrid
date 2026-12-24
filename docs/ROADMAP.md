# Roadmap

## Phase 1 — Safe foundation
- [x] Create clean hybrid repository and security baseline.
- [x] Add minimal backend health service and tests.
- [x] Add CI workflow for Python 3.11 and 3.12.
- [x] Add validated local settings and chat API boundary.
- [ ] Confirm CI passes after every change.

## Phase 2 — Assistant engine
- [x] Define provider interface and orchestration boundary.
- [ ] Implement and test a real language-model provider adapter.
- [ ] Add conversation persistence only after retention and deletion controls are designed.
- [ ] Add structured tool registry and permission policy.
- [ ] Connect J.A.R.V.I.S. personality instructions to the language-model adapter.

## Phase 3 — Voice and experience
- [x] Add Fish Audio TTS configuration using the user's selected voice ID.
- [x] Add a guarded speech synthesis API route.
- [ ] Configure and test a private Fish Audio API key locally.
- [ ] Add streaming speech playback and interruption.
- [ ] Add speech input (STT) and voice activity handling.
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

A phase is complete only when its code, tests and documentation are present. Roadmap checkboxes must not be treated as implemented functionality.
