# Karya: Requirements

> **Document Focus:** Behaviour of tasks in v0.1  
> **Authority:** [`sad.md`](../../../sad.md) Section 4  
> **Current Version:** `v1.5.0`  
> **Last Updated:** `2026-12-25`  
> **Associated CR:** [`CR-2026-0014`](../../changes/CR-2026-0014-v1.4-redesign.md)  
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

- **KR-10:** Move a task to a later day in one step. Only dates that are too early change.
- **KR-11:** Keep a history of start and due date changes, and show the latest five.
- **KR-12:** Set one reminder time on the due day.

- **KR-13:** Repeat a task daily, weekly, on chosen weekdays, every few days or monthly, with an optional end.
- **KR-14:** Finishing or skipping handles one occurrence and opens the next with its subtasks undone.
- **KR-15:** When later occurrences have come, only the latest stays open. Passed days are remembered without blame.
- **KR-16:** One occurrence can become a separate task.
- **KR-17:** Create, edit, archive and delete projects with a name, description, dates and status. A task can belong to one project.
- **KR-18:** Archiving or deleting a project never changes its tasks.
- **KR-19:** Show focused time beside the estimate.
- **KR-20:** Mark a task as **Doing**, on the board or its page. Finishing keeps the mark, so Undo returns to Doing. The next day of a repeating task starts again at To do.
- **KR-21:** Show tasks as a list or as a board with To do, Doing and Done. Done holds the last 7 days. Every move offers Undo and needs no dragging.
- **KR-22:** Quick capture can set an existing category, shown as an area with its own colour.

Completing a task that does not repeat leaves its subtasks unchanged.

## 4. Home

Home shows a greeting, how many of today's tasks are done, overdue tasks, the way into focus, today's intention, the next activity, today's tasks, what is later today, today's habits, active projects and the progress of each area over 30 days. Quick capture is the **+** in the bottom bar.

### Smart planning (v1.1)

- A task can wait for others. It is marked while they are open, and can still be completed.
- Circular links are refused. A repeating task cannot be waited for, because it is never finished.
- Repeats can use every few weeks or months, or a weekday such as the last Friday.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Initial version. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Marked active after authorization and implementation. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Added deferring, date history and due-day reminders. |
| `v1.2.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0005 | Added repeating tasks. |
| `v1.3.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0006 | Added projects and focused time. |
| `v1.4.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0011 | Added waiting tasks and more repeats. |
| `v1.5.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0014 | Added the board, the Doing state and the new Home. |
