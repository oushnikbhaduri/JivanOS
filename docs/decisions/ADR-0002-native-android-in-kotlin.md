# ADR-0002: Native Android in Kotlin

> **Document Focus:** Native Android in Kotlin  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0001`](../changes/CR-2026-0001-adopt-governance.md)  
> **Status:** `Accepted`  

## Context

The first draft proposed Flutter so that Windows and Linux could share the code. The owner needs the phone app first and is unsure about desktop. Screen-time features depend on Android's own interfaces.

## Decision

Build a native Android app in Kotlin. Decide on desktop later, as a separate version. The owner chose this on 2026-12-24.

## Alternatives

- **Flutter:** one codebase for desktop too, but native Android code would still be needed for Sanyam.
- **Web app:** cannot read app usage and gives weaker offline and reminder control.

## Consequences

Android features are directly available. A desktop version would need its own screens, so domain rules stay free of Android code.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0001 | Initial version. |
