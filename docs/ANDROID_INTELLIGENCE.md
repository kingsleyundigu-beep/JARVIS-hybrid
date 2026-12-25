# J.A.R.V.I.S. Android Intelligence Architecture

## Operating principle

The Android assistant is offline-first. Its command interpretation, local memory, supported actions, basic planning, time/date, arithmetic and countdown handling run on-device. The FastAPI backend and external AI providers are optional extensions, not prerequisites for core operation.

## Runtime layers

1. **Input layer** — typed text and Android speech recognition. Speech recognition requests offline processing where the installed speech service supports it; Android may still rely on a device speech service.
2. **Intent layer** — `JarvisIntelligence` classifies supported requests using deterministic patterns and context. It does not call a language model.
3. **Memory layer** — `JarvisMemory` stores explicit facts in a private SQLite database, retrieves matching facts, records a small local activity trail and keeps a context marker for simple corrections.
4. **Skill layer** — `PhoneActions` routes allow-listed phone commands; `LocalAssistant` handles greetings, date/time, safe arithmetic and a foreground-app countdown timer.
5. **Planning layer** — the current local planner decomposes broad goals into a transparent sequence and asks for missing constraints. It does not claim that planned actions have been executed.
6. **Reminder layer** — SQLite-backed reminders use Android's inexact idle-aware alarm API, deliver local notifications, and are restored after reboot. Countdown timers also schedule a persistent alarm so closing the dashboard does not discard the alert.
7. **Optional online layer** — unknown requests stay local by default. The user may explicitly enable Online Fallback in AI & Voice Providers. Local skills always run first.

## Local memory examples

- `Remember that my favourite colour is blue.`
- `What is my favourite colour?`
- `What do you remember about me?`
- `Forget my favourite colour.`
- `Actually my favourite colour is green.` immediately after a memory save updates that fact.

Facts and pending reminders are stored on the phone in app-private SQLite. They are not uploaded to the backend. The dashboard provides a review and clear-facts control. The activity trail stores skill categories and timestamps only, not raw conversation text; database upgrades erase raw utterances recorded by earlier builds. Android app data removal or uninstall removes the database. This initial implementation does not synchronise memories across devices.

## Safety model

- Phone actions remain allow-listed. Calls open the dialler; SMS opens an editable draft. J.A.R.V.I.S. does not silently place calls or send messages.
- Wi-Fi and Bluetooth commands open Android settings rather than bypassing protected system controls.
- The local planner describes steps but does not execute multi-step plans automatically.
- The memory system stores only explicit user instructions. It does not infer or silently save sensitive facts.
- Unknown requests do not trigger a cloud request unless Online Fallback is enabled by the user.
- The wake-word listener remains opt-in with a persistent Android notification.

## Current limits

This is a deterministic local assistant, not a general-purpose neural language model. It understands the command families implemented in its local skills; arbitrary conversation, open-ended factual questions and broad world knowledge remain limited offline. The current planner is a structured checklist generator, not an autonomous agent. Location-triggered reminders, calendar-style date parsing, multi-step action execution with confirmations, semantic memory search, import/export, encrypted memory backup and cross-device sync are not yet implemented. Reminder alarms use Android's inexact scheduling to respect battery policy; delivery may be delayed by Doze or manufacturer battery management. Notifications require the user to grant notification permission on Android 13 and newer. Force-stopping the app can prevent alarms from running until the app is opened again.

## Roadmap

- **Core brain:** expand intent grammar, entities, confidence scoring, clarification and command tests.
- **Memory and knowledge:** searchable personal knowledge, user-controlled retention, export/import and optional encrypted sync.
- **Reasoning and planning:** typed plans, precondition checks, approval gates, execution receipts and recovery after partial failure.
- **Android automation:** notification actions, supported Android intents and permission-aware workflows.
- **Voice/personality:** local command speech path, British English voice consistency and optional Fish Audio enhancement.
- **Interface:** visible offline/online state, memory controls, plan preview and action confirmation surfaces.

The architecture should remain lightweight and avoid shipping a large on-device language model on entry-level hardware unless a measured performance and storage budget justifies it.
