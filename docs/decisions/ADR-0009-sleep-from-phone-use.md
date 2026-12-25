# ADR-0009: Sleep From Phone Use

> **Document Focus:** How JivanOS learns sleep times  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-25`  
> **Associated CR:** [`CR-2026-0015`](../changes/CR-2026-0015-v1.5-nidra.md)  
> **Status:** `Accepted`  

## Context

Sleep tracking is only useful if it takes almost no effort. JivanOS has no watch, and it should not ask for more access than it needs.

## Decision

Add a module named Nidra. The owner can record sleep with two buttons. JivanOS also suggests a night from the longest time without phone use, through the Usage Access that Sanyam already has. A suggestion counts only after the owner accepts it.

## Alternatives

- **Health Connect or Samsung Health:** the best data with a watch, but it needs a health permission. It can be added later through its own decision.
- **Microphone or movement sensors:** more private data, more battery use and doubtful results.
- **Only manual entry:** simple, but easily forgotten.

## Consequences

No new permission is needed. Suggestions are guesses and are always shown as such.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Initial proposal. |
| `v1.0.1` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Accepted by the owner with the authorization of CR-2026-0015. |
