# Sankalpa: Contract

> **Document Focus:** Stored data and public interface of Sankalpa  
> **Authority:** [`sad.md`](../../../sad.md) Section 5; [requirements](requirements.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0008`](../../changes/CR-2026-0008-v0.6-sankalpa.md)  
> **Status:** `Active`  

## 1. Stored data

Every record also has a UUID, created and updated times, and a deleted marker, unless stated otherwise.

| Record | Main fields |
|---|---|
| Goal | title, description, term, target day, status |
| Milestone | goal, title, day, done time, order |
| Goal link | goal or milestone, item type, item ID |

## 2. Used by other modules

Goals linked to an item, and progress for a goal.

## 3. Backup

These records join the backup file under a new format version. Older backups stay readable. Exact column names are fixed in the committed Room schema.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0008 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0008 | Marked active after authorization and implementation. |
