# Atmachintan: Contract

> **Document Focus:** Stored data and public interface of Atmachintan  
> **Authority:** [`sad.md`](../../../sad.md) Section 5; [requirements](requirements.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0009`](../../changes/CR-2026-0009-v0.7-atmachintan.md)  
> **Status:** `Active`  

## 1. Stored data

Every record also has a UUID, created and updated times, and a deleted marker, unless stated otherwise.

| Record | Main fields |
|---|---|
| Daily reflection | day, intention, evening answers. One per day |
| Journal entry | day, text, tags |

## 2. Used by other modules

Today's intention.

## 3. Backup

These records join the backup file under a new format version. Older backups stay readable. Exact column names are fixed in the committed Room schema.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0009 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0009 | Marked active after authorization and implementation. |
