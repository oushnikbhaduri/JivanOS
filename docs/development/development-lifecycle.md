# Development Lifecycle and Version Roadmap

> **Document Focus:** Version order, scope and exit tests  
> **Authority:** [`sad.md`](../../sad.md) Section 4  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0002`](../changes/CR-2026-0002-v0.1-foundation-and-karya.md)  
> **Status:** `Proposed`  

JivanOS grows one useful module at a time. A version is finished when its exit test passes on the owner's phone, not when a date arrives.

## 1. Roadmap

| Version | Focus | Exit test |
|---|---|---|
| v0.1 | Karya: tasks, subtasks, quick capture, export and restore | One week of real use, and a backup restores after reinstalling |
| v0.2 | Calendar: events, time blocks and reminders | A full college week is planned and every reminder arrives |
| v0.3 | Abhyasa: habits and repeating items | Repeats are correct across a month end and a skipped day |
| v0.4 | Dhyana and projects | The timer stays correct with the screen off and the app closed |
| v0.5 | Sanyam: screen time and warnings | Totals are close to Android's own, and removed access is handled |
| v0.6 | Sankalpa: goals and milestones | One semester goal shows progress without a typed percentage |
| v0.7 | Atmachintan: reflection and summaries | A weekly summary matches a manual count |
| v1.0 | Stability and encrypted backup | Two weeks without lost data or a missed reminder |
| v1.1 | Smart planning | Defined in its CR |
| v1.2 | App blocking trial | Defined in its CR |
| v2.0 | Personal server and sync | Defined in its CR |
| v2.1 | Windows and Linux, optional | Decided after the mobile app works well |

## 2. Version numbers

- MINOR rises when a module or feature group arrives.
- PATCH rises for fixes.
- v1.0 means the app is trusted with all daily data.

## 3. Three separate approvals

1. **Authorize a CR:** work may begin.
2. **Merge:** the change is accepted into `main`.
3. **Release:** the owner approves a tag and an installable file.

## 4. Current state

v0.1 is implemented under [CR-2026-0002](../changes/CR-2026-0002-v0.1-foundation-and-karya.md) and awaits the owner's phone test and review.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0001 | Initial version. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Updated the current state for v0.1. |
