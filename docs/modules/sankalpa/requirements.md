# Sankalpa: Requirements

> **Document Focus:** Behaviour of Sankalpa  
> **Authority:** [`sad.md`](../../../sad.md) Section 4  
> **Current Version:** `v1.1.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0008`](../../changes/CR-2026-0008-v0.6-sankalpa.md)  
> **Status:** `Active`  

Sankalpa connects long-term direction to daily work.

## 1. Rules

- **SK-1:** Create goals with a description, term, target day and status.
- **SK-2:** Add ordered milestones, each with an optional day.
- **SK-3:** Link projects, tasks and habits to a goal or milestone. An item may support several goals.
- **SK-4:** Progress is completed milestones out of all milestones. Without milestones, it is completed linked tasks out of all linked tasks. Repeating tasks are left out, because they never finish.
- **SK-5:** The screen always states what progress is based on. No percentage can be typed.
- **SK-6:** Habits and focused time are shown as support and never change progress.
- **SK-7:** Deleting a goal removes links but never the linked items. Undo restores both.
- **SK-8:** Pausing or dropping a goal is a normal choice, shown without blame.

## 2. Not included

AI goal coaching.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0008 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0008 | Marked active after authorization and implementation. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0008 | Repeating tasks do not count towards progress. |
