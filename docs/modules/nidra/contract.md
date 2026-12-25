# Nidra: Contract

> **Document Focus:** Stored data and public interface of Nidra  
> **Authority:** [`sad.md`](../../../sad.md) Section 5; [requirements](requirements.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-25`  
> **Associated CR:** [`CR-2026-0015`](../../changes/CR-2026-0015-v1.5-nidra.md)  
> **Status:** `Active`  

## 1. Stored data

| Record | Main fields |
|---|---|
| Night | time in bed, time awake (empty while in bed), feeling |

Every night also has a UUID, created and updated times, and a deleted marker. The sleep goal and the choice about suggestions are settings of this phone and are not in the backup.

## 2. Repository interface

| Function | Result |
|---|---|
| `observeNights()` | Live list, newest first |
| `goToBed()` | Starts a night, or nothing while one is running |
| `save(night)` | Saves a finished night, or returns why it cannot be saved |
| `setDeleted(id, deleted)` | Marks as deleted or restores |
| `isAsleep()` | Whether a night is running, for the bedtime reminder |

## 3. Used from other modules

- **Sanyam:** `longestQuiet(from, until)`, the longest time without the phone. Nidra never reads app names or usage tables.
- **Calendar:** the shared reminders, with the owner `SLEEP`.

## 4. Used by other modules

Home shows the last night. The summary of Atmachintan reads the average and the missing days.

## 5. Backup

Nights joined the backup in version 11. A backup with overlapping nights is refused.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Initial version. |
| `v1.0.1` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Marked active after authorization and implementation. |
