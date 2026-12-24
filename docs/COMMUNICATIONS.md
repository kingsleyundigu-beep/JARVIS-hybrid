# J.A.R.V.I.S. Communications Design

## Implemented Android message-preview foundation

The Android app registers an opt-in NotificationListenerService for notifications from WhatsApp (com.whatsapp) and Gmail (com.google.android.gm).

It extracts only the preview fields Android exposes in those notifications. It does not sign into either account, query full chat/mail history, bypass notification privacy settings, or access messages that are not surfaced as notifications.

The message centre:
- Keeps at most 25 recent previews in private app SharedPreferences.
- Offers a manual read-aloud action using Android text-to-speech.
- Offers a short editable offline reply starter, copies it to the clipboard, and opens the source app.
- Includes a Clear history action.
- Never sends a message or email.

Notification access is highly sensitive. It is opt-in, Android displays its system warning, and the user can revoke it in Settings. Users should keep sensitive lock-screen previews disabled if they do not want message text visible to notification listeners.

## Remaining message integration work

The current reply helper is a generic offline starter, not a context-aware AI response. AI drafting should be added only after the user explicitly selects a message and is told whether its content will be sent to a configured cloud provider. Sending must remain a separate approval step.

Gmail API OAuth can support scoped message reading and draft creation after Google consent. WhatsApp has stricter supported integration boundaries; the app should use Android notification reply actions or an officially supported business integration, not scrape private app databases or automate taps. The current implementation does not reopen the exact conversation thread or send through either service.

## AI call receptionist architecture

A normal Android app cannot freely capture cellular-call audio and insert an AI into a SIM call. A call-screening service can screen calls and provide caller metadata, but it is not a general-purpose two-way audio bridge.

A reliable receptionist should use a supported telephony provider such as SIP/VoIP:
1. Route an opted-in business/personal number to a telephony provider.
2. Answer with a clearly disclosed AI identity: “I'm J.A.R.V.I.S., Kingsley's personal AI assistant.”
3. If Kingsley is unavailable, ask the caller to leave a message, store it securely with caller ID/time, and notify Kingsley.
4. If Kingsley is available, use a provider-supported warm transfer or conference bridge to connect the caller to Kingsley.
5. End the AI leg cleanly once the human takes over.
6. Provide controls for availability, allowed callers, quiet hours, voicemail retention/deletion and immediate disable.

Before implementation, choose a provider and number-routing arrangement, confirm Kenya coverage and costs, define call recording/consent notices, and test emergency calls and network failures. The app must never claim that a cellular call was answered or transferred unless the provider confirms the operation.
