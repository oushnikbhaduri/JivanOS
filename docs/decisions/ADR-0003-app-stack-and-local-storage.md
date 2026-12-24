# ADR-0003: App Stack and Local Storage

> **Document Focus:** App Stack and Local Storage  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0002`](../changes/CR-2026-0002-v0.1-foundation-and-karya.md)  
> **Status:** `Accepted`  

## Context

v0.1 needs screens, reliable local storage and a backup that can survive reinstalling.

## Decision

- **Screens:** Jetpack Compose, Material 3 and Navigation Compose
- **State:** ViewModel and StateFlow
- **Storage:** Room over SQLite, with schema files committed
- **Backup:** one versioned JSON file through kotlinx.serialization and Android's file picker
- **Object creation:** a small hand-written container, with no injection framework
- **Tests:** JUnit, Robolectric and Compose UI tests
- **Android range:** Android 12 to Android 17 (API 31 to 37)

Records use UUIDs and deleted markers. A task's category and tags are stored with the task, so each task can later sync as one unit.

## Alternatives

- **SQLDelight:** strong for shared code, but Room is the conventional Android choice.
- **Hilt:** useful in large apps and unnecessary for a few shared objects.
- **Copying the raw database as a backup:** fast, but unreadable and tied to one schema.
- **Encrypted backup now:** safer, but needs a recovery design. It is planned for v1.0.

## Consequences

The stack is conventional and testable. Until v1.0, anyone who obtains an exported backup file can read it.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Initial version. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Accepted by the owner with the authorization of CR-2026-0002. |
