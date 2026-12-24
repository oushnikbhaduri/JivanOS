# Rule 01: Architecture and Boundaries

> Authority: `sad.md` Sections 3 to 5

## 1. Layers

```
Screen → ViewModel → Repository → DAO → Room database
                ↘ Domain rules (plain Kotlin) ↙
```

| Forbidden | ID |
|---|---|
| A screen calling a repository, a DAO or the database | F1 |
| A DAO holding business rules | F2 |
| Domain code importing Android, Room or Compose | F3 |
| A module reading another module's tables or DAO | F4 |
| Business rules inside a composable | F5 |
| Network access without an accepted decision record | F6 |

## 2. Modules

- A module uses another only through the interface in its `contract.md`.
- Deadline, planned time and actual time stay separate concepts.
- Shared code stays generic. Module rules stay in their module.

## 3. Structural changes

A change that contradicts `sad.md` updates `sad.md` first, through its own CR. Moving major folders needs a recorded reason.
