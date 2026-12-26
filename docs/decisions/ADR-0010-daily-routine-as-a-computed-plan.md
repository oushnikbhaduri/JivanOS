# ADR-0010: Daily Routine as a Computed Plan

> **Document Focus:** How a day is planned  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.0`  
> **Last Updated:** `2026-12-26`  
> **Associated CR:** [`CR-2026-0016`](../changes/CR-2026-0016-v1.6-dinacharya.md)  
> **Status:** `Proposed`  

## Context

The owner wants every day planned from routines, events, habits and tasks. Stored plans for many days would soon disagree with those records.

## Decision

Add a module named Dinacharya. It stores base routines and the owner's changes and results for single days. The plan of a day is calculated from these and from the public interfaces of the other modules. Filling follows fixed rules: deadline, then priority, then age.

## Alternatives

- **Store a full plan for every day:** simple to read, but each new event or task would leave old plans wrong.
- **Extend day templates only:** templates copy items once and do not follow later changes.
- **Artificial intelligence:** hard to predict and to test, and it would need the internet.

## Consequences

The plan is always up to date and can be tested. Past days keep their recorded results. The calculation must stay fast, so a long view is limited to the days shown.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-26 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0016 | Initial proposal. |
