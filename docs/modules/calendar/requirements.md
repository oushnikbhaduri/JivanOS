# Calendar: Requirements

> **Document Focus:** Behaviour of Calendar  
> **Authority:** [`sad.md`](../../../sad.md) Section 4  
> **Current Version:** `v1.3.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0011`](../../changes/CR-2026-0011-v1.1-smart-planning.md)  
> **Status:** `Active`  

Calendar shows commitments and planned work in one place.

## 1. Rules

- **CA-1:** Create, edit and delete events with a title, start, end, category and notes. All-day events cover whole days.
- **CA-2:** An event cannot end before it starts. Events may cross midnight.
- **CA-3:** Give a task any number of time blocks. A block never changes the task's deadline.
- **CA-4:** Show agenda, day timeline and month views. Events, deadlines and task blocks have different icons and labels.
- **CA-5:** Warn before saving when timed events or blocks overlap. The user may save anyway. Items that only touch do not overlap.
- **CA-6:** Reschedule a block by editing its time. Defer a task to tomorrow or another day in one step.
- **CA-7:** Keep a history line when a task's dates change.
- **CA-8:** Add reminders at chosen times before an event or block, or at a chosen time on a task's due day.
- **CA-9:** Reminders return after a phone restart, an app update, and a time or time-zone change.
- **CA-10:** A reminder shows the title only when lock-screen settings allow it. It never appears for finished or deleted items.
- **CA-11:** Without notification permission, everything else works and the reason is explained.
- **CA-12:** Home shows the next activity and today's agenda.
- **CA-13:** Repeat an event with the same rules as a task. It keeps its clock time in its own time zone.
- **CA-14:** Change or delete only one day, or this and later days. Earlier days stay unchanged.

## 2. Not included

Week view, drag and drop, free-slot suggestions and calendar sync.

### Week view (v1.0)

The calendar also shows one week, Monday to Sunday, with every item of each day.

### Smart planning (v1.1)

- Suggestions stay inside working hours, before the deadline, and never overlap timed items. All-day events do not block them.
- A suggestion changes nothing until it is tapped and saved.
- A template shows every overlap before it is added, and one Undo removes all of it.
- Every drag has the same change available in the editor.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Marked active after authorization and implementation. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0005 | Added repeating events. |
| `v1.2.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0010 | Added the week view. |
| `v1.3.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0011 | Added smart planning. |
