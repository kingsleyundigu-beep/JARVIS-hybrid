# J.A.R.V.I.S. Wi-Fi Internet Calling

## Product decision

The first calling feature is app-to-app internet calling, not cellular-call interception. The user's personal Safaricom number and SIM remain unchanged. No call forwarding, paid telephone number, carrier integration, or mobile-network call charges are part of this feature.

A caller reaches the user through a J.A.R.V.I.S. contact ID or a shareable invite link. Both parties need an internet connection and a supported J.A.R.V.I.S. client. The first release should support Android-to-Android and Android-to-Windows calling only after the corresponding clients are ready.

## Intended call flow

1. The caller selects the user's J.A.R.V.I.S. contact and requests a call.
2. The service authenticates the caller, checks contact/privacy permissions, and sends an incoming-call notification to the user's enrolled devices.
3. J.A.R.V.I.S. answers only according to the user's explicit receptionist setting. The greeting must disclose that it is an AI assistant and ask the caller's purpose.
4. If the user marks themselves available and accepts, the call is handed off to the user in the J.A.R.V.I.S. app. The caller and user speak directly; the AI leaves the audio path.
5. If the user is unavailable or declines, J.A.R.V.I.S. offers to take a short message and notifies the user.
6. Either party can end the call or block/report the other contact.

## Free-first network design

- Use WebRTC for real-time audio.
- Start with a public STUN server for peer-to-peer connectivity testing. STUN is not a guarantee that every network topology will connect.
- A TURN relay is required for some restrictive NAT/firewall combinations. A public/free TURN service must not be assumed to exist or be reliable; operating a relay can create bandwidth and hosting costs.
- Use an authenticated signalling service (WebSocket or equivalent) to exchange call offers, answers, ICE candidates, and call state. Signalling carries metadata, not call audio.
- Use push notifications for incoming calls when the recipient app is backgrounded. Android push delivery and background execution are best-effort and must be tested on the target Samsung device.
- If a call cannot connect peer-to-peer and no TURN relay is configured, show a clear connection failure and offer a message instead of silently falling back to paid telephony.

## Identity and privacy

- Give each account a non-phone-number J.A.R.V.I.S. contact ID. Do not publish or expose the user's Safaricom number.
- Require account authentication, verified contact invitations, block/report controls, device enrollment and revocation before public availability.
- Do not allow anonymous callers to reach the AI receptionist by default. The user can explicitly enable an invite-link or allowlist mode.
- Show incoming caller identity and ask for permission before forwarding message content to a cloud AI provider.
- Do not record or retain call audio by default. If voicemail is enabled, disclose it, retain only the resulting message under a user-defined retention policy, and provide deletion controls.
- Encrypt signalling in transit and use WebRTC's built-in media encryption. Do not expose the development API publicly.
- Emergency calls and ordinary Safaricom calls remain outside this internet-calling feature.

## Availability and handoff

- The user must be able to set Available, Busy, or Do not disturb.
- The receptionist may warm-transfer only after the user explicitly accepts the incoming call.
- If the user does not accept within the configured timeout, the assistant returns to the caller and offers message-taking.
- Avoid call loops: this is a separate app-to-app contact, not forwarding back to the user's Safaricom number.

## Delivery stages

1. Design and threat model: identity, invitation, consent, availability, abuse limits, retention and account recovery.
2. Secure signalling prototype: authenticated WebSocket signalling, call state machine, rate limits and tests; no audio bridge yet.
3. WebRTC audio prototype: foreground app-to-app audio, STUN connectivity tests and explicit hang-up.
4. Incoming-call notifications and background behaviour on Android; verify Samsung battery restrictions and notification permission.
5. AI receptionist greeting and message-taking, with explicit cloud-processing disclosure and deletion controls.
6. Warm transfer from AI to the user's app, tested on Android and Windows.
7. Optional TURN relay only if required; disclose any hosting/bandwidth cost before enabling it.

## Current status

This document records the agreed direction only. Internet calling, contact IDs, signalling, WebRTC audio, push notifications, AI call answering and warm transfer are not implemented yet. Do not describe the feature as available until the security, connectivity, background-notification and handoff tests pass.
