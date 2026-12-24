# ADR-0004: Reminders and Exact Alarms

> **Document Focus:** Reminders and Exact Alarms  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0004`](../changes/CR-2026-0004-v0.2-calendar-and-reminders.md)  
> **Status:** `Accepted`  

## Context

Calendar reminders must arrive on time when the app is closed.

## Decision

Use AlarmManager with three permissions:

- `POST_NOTIFICATIONS`, requested when the first reminder is added
- `USE_EXACT_ALARM`, which Android grants to calendar and alarm apps. Android 12 uses `SCHEDULE_EXACT_ALARM` instead.
- `RECEIVE_BOOT_COMPLETED`, to set reminders again after a restart

## Alternatives

- **WorkManager only:** simpler, but reminders can be late.
- **A service that always runs:** wastes battery and shows a constant notification.

## Consequences

Reminders are precise, but Samsung battery settings can still interfere. The app will explain how to exempt it, and a phone test is required.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Accepted by the owner with the authorization of CR-2026-0004. |
