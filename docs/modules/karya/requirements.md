# Karya: Requirements

> **Document Focus:** Behaviour of tasks in v0.1  
> **Authority:** [`sad.md`](../../../sad.md) Section 4  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0002`](../../changes/CR-2026-0002-v0.1-foundation-and-karya.md)  
> **Status:** `Active`  

Karya captures, organises and completes tasks. Projects, repetition, time blocks and dependencies come in later versions.

## 1. Task fields

| Field | Rule |
|---|---|
| Title | Required, trimmed |
| Notes | Optional text |
| Priority | Low, Normal, High or Urgent. Normal by default |
| Category | Optional single name |
| Tags | Optional, unique regardless of capital letters |
| Start date, due date | Optional days. Start cannot be after due |
| Estimate | Optional whole minutes, above zero |
| Subtasks | Ordered, each with a title and a done state |

## 2. Lists

Each task appears in exactly one list, checked in this order:

1. **Archive:** archived
2. **Done:** completed
3. **Inbox:** no start or due date
4. **Today:** start or due date is today or earlier
5. **Upcoming:** every date is in the future

Overdue tasks come first in Today, then higher priority. Lists update when the date changes.

## 3. Actions

- **KR-1:** Capture a task from Home or Karya with only a title, optionally due today or tomorrow.
- **KR-2:** Create, view, edit, complete and reopen a task.
- **KR-3:** Archive, unarchive and delete a task.
- **KR-4:** Completing, archiving and deleting offer Undo.
- **KR-5:** Leaving the editor with unsaved changes asks first.
- **KR-6:** Export all data to a file the user chooses.
- **KR-7:** Restore validates the file, shows its task count and asks before replacing data. It offers Undo afterwards.
- **KR-8:** A damaged, unrelated or newer file changes nothing and explains why.
- **KR-9:** Everything works in airplane mode and survives a restart.

Completing a task does not change its subtasks.

## 4. Home

Home shows the date, quick capture, today's tasks, and small counts for today, done today and inbox.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Initial version. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Marked active after authorization and implementation. |
