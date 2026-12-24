# Architecture

## Design principle: local-first, cloud-enhanced

J.A.R.V.I.S. must remain useful when the internet, OpenAI, or a speech provider is unavailable. Cloud AI is an optional intelligence upgrade, not the sole execution engine.

## Layers

1. **Experience layer** — Android and Windows interfaces, accessibility-aware layouts, voice controls and the animated visualizer.
2. **Local assistant core** — deterministic intent routing, basic command handling, local time/date, arithmetic, local timers, local settings and approved device capabilities. These must not require a model request.
3. **Assistant orchestration** — chooses local handlers first, then eligible cloud providers; reports offline limitations honestly.
4. **Provider adapters** — replaceable language, speech-to-text and text-to-speech providers. Provider credentials stay server-side. Provider outages must not disable local commands.
5. **Capability services** — narrowly scoped Windows and Android capabilities exposed through explicit interfaces, with allowlists and confirmation for consequential actions.
6. **Pairing and sync** — authenticated device enrollment, revocation and encrypted communication. This layer must be designed before remote control is enabled.

## Offline behaviour

- Local commands are evaluated before cloud AI.
- Basic greetings, help, time, date and safe arithmetic are handled locally.
- Countdown timers can be created, polled, and cancelled through the local timer API without a model request.
- The timer registry is in-memory and process-local. Timers do not survive an API restart; clients must poll for completion. Notifications and natural-language timer intents are not implemented yet.
- If cloud AI is unconfigured or unavailable, the assistant returns an honest local fallback instead of failing the entire chat request.
- Complex reasoning, live research and other cloud-dependent tasks are clearly identified as unavailable offline.
- Local speech recognition and a system/offline TTS fallback are planned so Fish Audio is not a single point of failure.

## Deployment boundary

During local development the API listens on 127.0.0.1. Do not bind to 0.0.0.0 or expose a port publicly until authentication, TLS, rate limiting and threat-model review are complete.
