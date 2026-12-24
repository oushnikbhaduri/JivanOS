# Dhyana: Contract

> **Document Focus:** Stored data and public interface of Dhyana  
> **Authority:** [`sad.md`](../../../sad.md) Section 5; [requirements](requirements.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0006`](../../changes/CR-2026-0006-v0.4-dhyana-and-projects.md)  
> **Status:** `Active`  

## 1. Stored data

Every record also has a UUID, created and updated times, and a deleted marker, unless stated otherwise.

| Record | Main fields |
|---|---|
| Focus session | task, project, planned lengths, start, end, state |
| Session event | session, type, time, note |

## 2. Used by other modules

Focused time for a task, project or date range.

## 3. Backup

These records join the backup file under a new format version. Older backups stay readable. Exact column names are fixed in the committed Room schema.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0006 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0006 | Marked active after authorization and implementation. |
