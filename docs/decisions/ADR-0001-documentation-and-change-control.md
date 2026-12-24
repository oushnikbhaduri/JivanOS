# ADR-0001: Documentation and Change Control

> **Document Focus:** Documentation and Change Control  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0001`](../changes/CR-2026-0001-adopt-governance.md)  
> **Status:** `Proposed`  

## Context

AI agents will do much of the work across many sessions and cannot be relied on to remember earlier ones. The owner already uses a proven governance model in another project and asked for the same approach here.

## Decision

Use `AGENTS.md` as the single entry point, with shared rules and workflows in `.agents/`. Require an authorized Change Record before implementation, and keep versioned specifications, decision records and walkthroughs.

Tool folders such as `.claude/` and `.gemini/` only point to these shared files.

## Alternatives

- **README only:** simpler, but decisions and approvals would be lost.
- **Separate rules for each AI tool:** they would drift apart.
- **An exact copy of the other project's documents:** they describe a multi-user web system, a team and private infrastructure.

## Consequences

Each change needs more writing and a deliberate pause. In return, any agent or person can see what was approved, why, and how it was checked.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0001 | Initial version. |
