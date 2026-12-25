# Sanyam: Contract

> **Document Focus:** Stored data and public interface of Sanyam  
> **Authority:** [`sad.md`](../../../sad.md) Section 5; [requirements](requirements.md)  
> **Current Version:** `v1.2.0`  
> **Last Updated:** `2026-12-25`  
> **Associated CR:** [`CR-2026-0015`](../../changes/CR-2026-0015-v1.5-nidra.md)  
> **Status:** `Active`  

## 1. Stored data

Every record also has a UUID, created and updated times, and a deleted marker, unless stated otherwise.

| Record | Main fields |
|---|---|
| Daily app usage | day, app ID, duration, complete or partial |
| App limit | app ID, daily minutes, warning point |
| App block | app ID, during focus, after the limit |
| Block override | app ID, reason, time |

## 2. Used by other modules

Total and per-app usage for a day. `longestQuiet(from, until)` gives Nidra the longest time without the phone.

## 3. Backup

These records join the backup file under a new format version. Older backups stay readable. Exact column names are fixed in the committed Room schema.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Marked active after authorization and implementation. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0012 | Added blocking rules and overrides. |
| `v1.2.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Added the quiet time that Nidra uses. |
