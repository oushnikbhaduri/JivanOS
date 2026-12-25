# Karya: Contract

> **Document Focus:** Stored data, backup format and repository interface for v0.1  
> **Authority:** [ADR-0003](../../decisions/ADR-0003-app-stack-and-local-storage.md); [requirements](requirements.md)  
> **Current Version:** `v1.12.0`  
> **Last Updated:** `2026-12-25`  
> **Associated CR:** [`CR-2026-0015`](../../changes/CR-2026-0015-v1.5-nidra.md)  
> **Status:** `Active`  

## 1. Stored data

```mermaid
erDiagram
    TASKS ||--o{ SUBTASKS : contains
    TASKS {
        text id PK
        text title
        text notes
        text priority
        text category
        text tags
        text startDate
        text dueDate
        int estimateMinutes
        int completedAt
        int archivedAt
        int doingAt
        int createdAt
        int updatedAt
        int deletedAt
    }
    SUBTASKS {
        text id PK
        text taskId FK
        text title
        int isDone
        int sortOrder
        int createdAt
        int updatedAt
        int deletedAt
    }
```

Status: `Implemented`. The authoritative schema is in `app/schemas/`.

- IDs are UUIDs. Times are UTC milliseconds. Dates are ISO days.
- `tags` is a JSON list.
- A null `completedAt`, `archivedAt` or `deletedAt` means the state does not apply.

## 2. Repository interface

| Function | Result |
|---|---|
| `observeTasks()` | Live list of tasks that are not deleted |
| `find(id)` | One task, or nothing |
| `capture(title, dueDate, projectId, category)` | Creates a task. Only the title is required |
| `save(task)` | Saves the task and its subtasks together |
| `setDone(id, done)` | Completes or reopens |
| `setCompletedAt(id, completedAt)` | Puts back an earlier completion state, for Undo |
| `setDoing(id, doing)` | Marks work as begun or not |
| `setArchived(id, archived)` | Archives or unarchives |
| `setDeleted(id, deleted)` | Marks as deleted or restores |
| `finishOccurrence(task, state)` | Finishes or skips one occurrence, and returns its undo |
| `separateOccurrence(task)` | Turns one occurrence into its own task |
| `rollForward(today)` | Opens the latest occurrence and records passed days |
| `observeOccurrences()` | Finished, skipped and missed days |
| `setWaitsFor(id, others)` | Sets which tasks come first, and refuses circles |
| `observeDateChanges(id)` | Earlier dates of a task, newest first |

`ProjectRepository` has `observeProjects()`, `save(project)`, `setArchived(id, archived)` and `setDeleted(id, deleted)`.

`ProfileRepository` holds the one name in the `profile` table, with `name` and `setName(name)`. It belongs to the whole app.

`BackupRepository` has `createBackup()` and `restore(backup)`, and covers every module.

## 3. Backup format

A JSON file with `format` set to `jivanos-backup`, `version` set to `11`, `exportedAt` and one list for each table. Files from versions 1 to 10 still open. A repeating rule is stored as one line: first day, frequency, interval, weekdays, last day, count and week of the month. It includes deleted markers.

Since v1.0 this text is compressed and encrypted inside a second JSON file. That file has `format` set to `jivanos-encrypted-backup`, its own `version`, the PBKDF2 `iterations`, `salt`, `nonce` and `data`. Readable files from earlier versions still open.

A restore is refused when the format or version is unknown, an ID repeats, a subtask has no task, a title is blank, a date is invalid, an estimate is not above zero, or the file is over 50 MB.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Initial version. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Marked active. Added `setCompletedAt` for Undo and the restore checks. |
| `v1.2.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Added date history, and moved backup functions to a shared repository. |
| `v1.3.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0005 | Added the repeating rule and occurrence history. |
| `v1.4.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0006 | Added projects. |
| `v1.5.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Raised the backup version for screen time. |
| `v1.6.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0008 | Raised the backup version for goals. |
| `v1.7.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0009 | Raised the backup version for reflections. |
| `v1.8.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0010 | Described encrypted backup files. |
| `v1.9.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0011 | Added task links and the weekday of monthly rules, and raised the backup version. |
| `v1.10.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0012 | Raised the backup version for app blocking. |
| `v1.11.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0014 | Added the Doing time, the profile and backup version 10. |
| `v1.12.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Raised the backup to version 11. |
