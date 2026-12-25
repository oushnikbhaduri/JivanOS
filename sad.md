# JivanOS: Software Architecture Document

> **Document Focus:** System purpose, structure, invariants and constraints  
> **Authority:** Project owner  
> **Current Version:** `v1.11.0`  
> **Last Updated:** `2026-12-25`  
> **Associated CR:** [`CR-2026-0015`](docs/changes/CR-2026-0015-v1.5-nidra.md)  
> **Status:** `Proposed`  

This is the highest technical authority in the repository. It becomes binding when the owner merges it.

## 1. Purpose

JivanOS gives one person a single private place for tasks, time, habits, focus, screen time, goals and reflection. The phone is the main workspace, and every daily action works without a network or account.

## 2. Principles

1. Offline first
2. Data owned by the user and stored locally
3. Private by default
4. Calm, without guilt or pressure
5. One shared model of time across modules
6. Growth one module at a time

## 3. Structure

```mermaid
flowchart TD
    UI["Screens (Jetpack Compose)"] --> VM["ViewModels"]
    VM --> REPO["Repositories"]
    REPO --> DAO["Room DAOs"]
    DAO --> DB["SQLite database on the phone"]
    VM --> DOMAIN["Domain rules (plain Kotlin)"]
    REPO --> DOMAIN
    REPO --> BACKUP["Backup file chosen by the user"]
```

Status: `Implemented` for the foundation, Karya, Calendar, Abhyasa, Dhyana, Sanyam, Sankalpa, Atmachintan and Nidra. The app starts as one Gradle module with packages for `domain`, `data` and `ui`.

The domain package has no Android imports, so a later desktop version could reuse it.

## 4. Modules

| Module | Purpose | First version |
|---|---|---|
| Karya | Tasks and projects | v0.1 |
| Calendar | Events and time blocks | v0.2 |
| Abhyasa | Habits and routines | v0.3 |
| Dhyana | Focus and actual time | v0.4 |
| Sanyam | Screen time and limits | v0.5 |
| Sankalpa | Goals and milestones | v0.6 |
| Atmachintan | Reflection and summaries | v0.7 |
| Nidra | Sleep | v1.5 |

Home combines what these modules expose. It owns no data.

The backup component is the only one that reads every module's tables, because a backup must be complete.

## 5. Data invariants

- **D1:** Every synchronizable record has a UUID, created and updated times, and a deleted marker.
- **D2:** A deadline, planned time and actual time are never stored as one value.
- **D3:** Time blocks are separate records, so one task can have several.
- **D4:** One occurrence of a repeating item can be skipped or moved without changing the rest.
- **D5:** Links between goals and other items are stored explicitly.
- **D6:** An update never erases existing data.
- **D7:** A backup is complete, versioned and validated before it is restored.

D3 to D5 apply when their modules arrive.

## 6. Privacy and security

- **S1:** The app uses the internet only to find and download its own updates from GitHub, and sends no personal data (ADR-0008). Any other network use needs its own decision.
- **S2:** App data is excluded from Android cloud backup.
- **S3:** Sensitive access is optional, explained and requested only when needed.
- **S4:** Signing keys stay outside the repository.
- **S5:** Backups are encrypted with a password that only the owner knows (ADR-0006). The app warns that it cannot be recovered.
- **S6:** App blocking is off by default, always leaves a way out and never covers calls, emergency functions or settings (ADR-0007).

## 7. Quality

Domain rules, storage, migrations and backups have automated tests. Reminders, timers and screen time also need tests on the owner's phone. GitHub Actions runs the shared checks.

## 8. Design

The interface is modern, clear and quiet. Accessibility and Undo are requirements, not polish. Rule 09 holds the details.

- The owner chooses a colour theme, light or dark. Every theme meets the same contrast rules.
- Each area, such as tasks or habits, has its own colour. Colour is never the only sign.
- Four main pages sit in the bottom bar. Everything else is in the left menu, which can grow.
- Movement never delays data and can be reduced.
- All text is in English script.

## 9. Future sync

Sync through a personal server is planned for v2.0 and needs its own decisions. Local reads and writes will never depend on it.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0001 | Initial version. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Recorded that the foundation and Karya are implemented. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Recorded that Calendar and reminders are implemented. |
| `v1.2.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0005 | Recorded that Abhyasa and repetition are implemented. |
| `v1.3.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0006 | Recorded that Dhyana and projects are implemented. |
| `v1.4.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Recorded that Sanyam is implemented. |
| `v1.5.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0008 | Recorded that Sankalpa is implemented. |
| `v1.6.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0009 | Recorded that Atmachintan is implemented. |
| `v1.7.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0010 | Recorded encrypted backup. |
| `v1.8.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0012 | Recorded the limits of app blocking. |
| `v1.9.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0013 | Allowed internet access only for app updates. |
| `v1.10.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0014 | Replaced the one fixed colour set with themes, added the left menu and set English script only. |
| `v1.11.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Recorded Nidra. |
