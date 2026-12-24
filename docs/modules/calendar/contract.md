# Calendar: Contract

> **Document Focus:** Stored data and public interface of Calendar  
> **Authority:** [`sad.md`](../../../sad.md) Section 5; [requirements](requirements.md)  
> **Current Version:** `v1.2.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0011`](../../changes/CR-2026-0011-v1.1-smart-planning.md)  
> **Status:** `Active`  

## 1. Stored data

Every record also has a UUID, created and updated times, and a deleted marker, unless stated otherwise.

| Record | Main fields |
|---|---|
| Event | title, start, end, time zone, all-day days, category, notes |
| Time block | task, start, end, time zone |
| Reminder | owner type and ID, minutes before or fixed time |
| Task date change | task, old and new dates, time |
| Event skip | event, day left out of its series |
| Working hours | weekday, on or off, start, end |
| Template | name, day or week |
| Template item | title, category, day, start, length |

Events also store an optional repeating rule.

## 2. Used by other modules

A read-only list of timed items for a date range. Karya provides tasks through its own interface.

## 3. Backup

These records join the backup file under a new format version. Older backups stay readable. Exact column names are fixed in the committed Room schema.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Marked active after authorization and implementation. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0005 | Added the repeating rule and left-out days. |
| `v1.2.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0011 | Added working hours and templates. |
