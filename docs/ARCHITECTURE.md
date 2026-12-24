# Architecture

## Design
J.A.R.V.I.S. is split into independently testable layers:

1. **Experience layer** — Android and Windows interfaces, accessibility-aware layouts, voice controls and the animated visualizer.
2. **Assistant orchestration** — conversation state, intent routing, tool selection and confirmation policy.
3. **Provider adapters** — replaceable language, speech-to-text and text-to-speech providers. Provider credentials stay server-side.
4. **Capability services** — narrowly scoped Windows and Android capabilities exposed through explicit interfaces.
5. **Pairing and sync** — authenticated device enrollment, revocation and encrypted communication. This layer must be designed before remote control is enabled.

## Initial implementation
The first milestone is a small FastAPI service with a health endpoint. No shell execution, remote access, model calls or device-control endpoints are enabled in this foundation.

## Deployment boundary
During local development the API listens on 127.0.0.1. Do not bind to 0.0.0.0 or expose a port publicly until authentication, TLS, rate limiting and threat-model review are complete.
