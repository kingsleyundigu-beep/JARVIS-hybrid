# Security Policy

## Reporting
Please do not publish credentials, personal data, exploitable vulnerabilities, or private device information in issues. Report security concerns privately to the repository owner through GitHub's private vulnerability reporting feature, if enabled.

## Development rules
- Never commit secrets or real user data.
- Bind local development services to loopback by default.
- Validate inputs at every API boundary.
- Do not expose arbitrary shell execution or unrestricted filesystem access.
- Require explicit user confirmation before sending messages, making purchases, deleting data, installing software, or taking other consequential actions.
- Keep phone pairing authenticated, revocable and scoped.
- Log security events without recording passwords, tokens, message contents or other sensitive payloads.
