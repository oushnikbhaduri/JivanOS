# ADR-0005: Usage Access and Background Checks

> **Document Focus:** Usage Access and Background Checks  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.1.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0007`](../changes/CR-2026-0007-v0.5-sanyam.md)  
> **Status:** `Accepted`  

## Context

Sanyam needs app usage and occasional checks while the app is closed.

## Decision

Request special Usage Access (`PACKAGE_USAGE_STATS`) only inside Sanyam. Check about every 15 minutes with an inexact repeating alarm that runs only while the phone is awake. Find app names through launcher visibility, without permission to list every installed app.

## Alternatives

- **WorkManager:** the first proposal. It would add a library and a network-state permission without improving this check.
- **Accessibility service:** more immediate, but can read screens.
- **A service that always runs:** faster warnings with a higher battery cost.

## Consequences

No screen content is read. Warnings can be late, and Android may delay them further.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Initial proposal. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Replaced WorkManager with an inexact alarm, which needs no library or network permission. |
| `v1.1.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Accepted by the owner with the authorization of CR-2026-0007. |
