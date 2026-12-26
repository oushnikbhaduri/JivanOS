# ADR-0012: Home Screen Widgets

> **Document Focus:** How widgets are built  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.0`  
> **Last Updated:** `2026-12-26`  
> **Associated CR:** [`CR-2026-0018`](../changes/CR-2026-0018-v1.8-widgets.md)  
> **Status:** `Proposed`  

## Context

Fourteen widgets need one look, ten themes, resizing and safe actions.

## Decision

Add `androidx.glance:glance-appwidget` 1.2.0, the stable release of Google's widget library. Widgets read and change data only through the repositories, and ask the lock before any change.

## Alternatives

- **Classic layout files:** no library, but far more code for 14 widgets and their themes.
- **Only one large widget:** less work, but the owner asked for all sizes.

## Consequences

One more library to keep up to date. Widgets are a new outer layer with the same rules as a screen: no business rules and no direct database access.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-26 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0018 | Initial proposal. |
