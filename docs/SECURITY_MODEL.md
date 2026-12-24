# Security Model

## Trust boundaries
- The Android app and Windows host are separate devices and must not trust each other merely because they share a network.
- Model providers are external services; only the minimum required prompt data should be sent.
- Tool execution is a privileged boundary and must be isolated from ordinary conversation.

## Required controls before remote pairing
- One-time pairing challenge with strong random material.
- Device-specific credentials stored using platform secure storage.
- TLS for all network traffic.
- Revocation and rotation of device credentials.
- Rate limiting and replay protection.
- Per-capability authorization and clear user consent.
- No public unauthenticated control endpoints.

## High-impact actions
Sending communications, purchases, payments, deleting files, installing software, changing security settings and executing commands require a clear preview and explicit confirmation. Banking, wallet and password-manager interactions are out of scope for unattended automation.

## Data minimization
Do not log secrets, authentication headers, raw audio/video, or full conversation content by default. Provide user-visible controls for retention and deletion before persistent memory is introduced.
