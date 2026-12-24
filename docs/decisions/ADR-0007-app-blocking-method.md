# ADR-0007: App Blocking Method

> **Document Focus:** App Blocking Method  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.1.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0012`](../changes/CR-2026-0012-v1.2-app-blocking.md)  
> **Status:** `Accepted`  

## Context

Android offers no general blocking feature for ordinary apps. Android 17 can deny the accessibility interface to apps that are not accessibility tools when Advanced Protection is on.

## Decision

Detect the open app through Usage Access while blocking is active, and cover it with a JivanOS screen. This needs `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_SPECIAL_USE`, with a visible notification.

Blocking is off by default and marked experimental.

The calm screen is an ordinary full-screen activity. The overlay permission lets Android open it from the background. Unlike a floating window, it can always be left with Home or Back, so it cannot get stuck.

## Alternatives

- **Accessibility service:** quicker, but could read screen content and may be denied by Android.
- **Device owner mode:** strong, but requires resetting the phone.

## Consequences

A blocked app can appear for a moment, and a determined user can bypass it. Phone, dialler, settings and emergency functions are never blocked.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0012 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0012 | Accepted by the owner with the authorization of CR-2026-0012. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0012 | Recorded that the calm screen is an ordinary full screen, not a floating window. |
