# Development Lifecycle and Version Roadmap

> **Document Focus:** Version order, scope and exit tests  
> **Authority:** [`sad.md`](../../sad.md) Section 4  
> **Current Version:** `v1.8.0`  
> **Last Updated:** `2026-12-26`  
> **Associated CR:** [`CR-2026-0016`](../changes/CR-2026-0016-v1.6-dinacharya.md)  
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
| v1.3 | In-app updates | Defined in its CR |
| v1.4 | Redesign, themes and left menu | Defined in its CR |
| v1.5 | Nidra: sleep tracking | Defined in its CR |
| v1.6 | Dinacharya: daily routine, sleep sessions and habit times | Defined in its CR |
| v1.7 | App lock | Defined in its CR |
| v1.8 | Home screen widgets | Defined in its CR |
| v2.0 | Personal server and sync | Defined in its CR |
| v2.1 | Windows and Linux, optional | Decided after the mobile app works well |

## 2. Consecutive delivery (proposed in CR-2026-0003)

At the owner's request, v0.2 to v1.2 are built one after another without waiting for each phone test.

- Each version still has its own authorized CR, tests, walkthrough and pull request.
- The automated checks must pass before the next version starts.
- Each version is published as a **pre-release**. Exit tests stay open until the owner confirms them during daily use.
- A fault he reports gets its own CR and is fixed before new features.
- Work stops for his decision if scope, privacy or data safety changes from the approved CR.
- v2.0 and v2.1 are not part of this plan.

## 3. Version numbers

- MINOR rises when a module or feature group arrives.
- PATCH rises for fixes.
- v1.0 means the app is trusted with all daily data.

## 4. Three separate approvals

1. **Authorize a CR:** work may begin.
2. **Merge:** the change is accepted into `main`.
3. **Release:** the owner approves a tag and an installable file.

## 5. Current state

v0.1 to v1.5 are implemented, merged and published as pre-releases, listed in the [release index](../releases/INDEX.md). They await the owner's phone tests before any becomes a full release. He began using v1.5 on 2026-12-26. v1.6 to v1.8 are proposed and await his authorization.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0001 | Initial version. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Updated the current state for v0.1. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0003 | Proposed consecutive building of Android versions, with pre-releases before phone confirmation. |
| `v1.2.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0013 | Added v1.3 and updated the current state. |
| `v1.3.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0013 | Recorded that v1.3 is implemented. |
| `v1.4.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0014 | Added v1.4 and v1.5, and updated the current state. |
| `v1.5.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0014 | Recorded that v1.4 is implemented. |
| `v1.6.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Recorded that v1.5 is implemented. |
| `v1.7.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Recorded the first pre-releases. |
| `v1.8.0` | 2026-12-26 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0016 | Added v1.6 to v1.8. |
