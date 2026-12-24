# ADR-0005: Usage Access and Background Checks

> **Document Focus:** Usage Access and Background Checks  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0007`](../changes/CR-2026-0007-v0.5-sanyam.md)  
> **Status:** `Proposed`  

## Context

Sanyam needs app usage and occasional checks while the app is closed.

## Decision

Request special Usage Access (`PACKAGE_USAGE_STATS`) only inside Sanyam. Add the WorkManager library for checks about every 15 minutes. Find app names through launcher visibility, without permission to list every installed app.

## Alternatives

- **Accessibility service:** more immediate, but can read screens.
- **A service that always runs:** faster warnings with a higher battery cost.

## Consequences

No screen content is read. Warnings can be late, and Android may delay them further.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Initial proposal. |
