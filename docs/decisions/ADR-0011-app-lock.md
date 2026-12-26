# ADR-0011: App Lock

> **Document Focus:** How JivanOS is locked  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.0`  
> **Last Updated:** `2026-12-26`  
> **Associated CR:** [`CR-2026-0017`](../changes/CR-2026-0017-v1.7-app-lock.md)  
> **Status:** `Proposed`  

## Context

The owner wants a fingerprint and PIN lock with a pause of a few minutes, and a safe way back when he forgets the PIN.

## Decision

Use the fingerprint window that is part of Android, with the new permission `USE_BIOMETRIC`. Store only a salted, slow hash of the PIN on this phone, never in the backup. Measure inactivity with the clock that runs since the phone started, so changing the time does not help. The phone's own screen lock can always open the app.

## Alternatives

- **Only the phone's screen lock:** the least code, but the owner wants a separate PIN.
- **The AndroidX biometric library:** useful for older phones. JivanOS needs Android 12 or later, where the built-in window is enough.
- **Encrypting the database with the PIN:** stronger, but a forgotten PIN would destroy all data.

## Consequences

The lock guards the screens, not the stored files, which Android already encrypts and keeps away from other apps. Screenshots by the owner stay possible.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-26 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0017 | Initial proposal. |
