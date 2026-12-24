# JivanOS: Agent Instructions

Every AI agent and human contributor starts here.

## 1. Project identity

- **Name:** JivanOS (जीवनOS)
- **What it is:** an offline-first Android app for managing one person's tasks, time, habits, focus, screen time, goals and reflection
- **Owner and only target user:** Oushnik Bhaduri (@oushnikbhaduri). Others may use the app, but needs are judged by his use.
- **Technology:** native Android in Kotlin, for phones first
- **This repository is public.** Never commit personal data, keys or private project material.

Agents are engineering assistants. They do not own the architecture and hold no approval authority.

## 2. Mandatory reading order

Before changing anything:

1. This file
2. `.agents/README.md` and every rule in `.agents/rules/`
3. `sad.md`, the architecture authority
4. Accepted decisions in `docs/decisions/`
5. The module's `requirements.md` and `contract.md` in `docs/modules/<name>/`
6. The active Change Record in `docs/changes/`

If a document is missing or two documents conflict, report it. Do not invent a replacement policy.

## 3. No unapproved implementation

Do not write or change app code until a Change Record (CR) exists, its readiness review is recorded, and the owner has explicitly authorized that CR. A general request, a passing test or a technical preference is not authorization.

## 4. Stop gate

After a verdict of `READY` or `READY WITH ASSUMPTIONS`, stop and say:

> Readiness review complete. Awaiting explicit authorization from the directing developer before beginning implementation.

## 5. Engineering constraints

- Keep the layers and module boundaries (Rule 01).
- Keep personal data on the device and keys out of the repository (Rule 02).
- Never lose stored data. Every schema change has a tested migration (Rule 03).
- Keep module contracts and the backup format compatible (Rule 04).
- Follow the calm, accessible design standards (Rule 09).
- Add a dependency or a permission only with a decision record.

## 6. Verification

```bash
python3 tools/verify_documentation.py
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The Gradle command applies once the app project is merged. Report exact commands and results, including failures and checks that could not run.

## 7. Documentation

Every material change references its CR and updates the affected documents in the same pull request. Any edit to a governed document, even one word, bumps its version and adds a row to its Revision History (Rule 06).

## 8. Git

Work on a branch, open a pull request and let the owner merge it. Never push directly to `main`, force-push a shared branch or skip hooks (Rule 07).

## 9. Definition of done

- Acceptance criteria are met, with recorded evidence.
- Tests and checks have run, and their results are reported honestly.
- Documents, changelog and walkthrough match the change.
- The owner has reviewed and accepted it.
- Remaining risks are written down.

## 10. Conflicts and deviations

If instructions conflict, stop the affected work and ask. If files were changed without authorization, follow the Stop-and-Disclose protocol in Rule 08.

## 11. Key locations

| Purpose | Location |
|---|---|
| Architecture authority | `sad.md` |
| Rules, always active | `.agents/rules/` |
| Workflows, read when needed | `.agents/workflows/` |
| Documentation and change policy | `docs/development/documentation-and-change-control.md` |
| Version roadmap | `docs/development/development-lifecycle.md` |
| Decisions | `docs/decisions/` |
| Module specifications | `docs/modules/<name>/` |
| Change Records | `docs/changes/` |
| Walkthroughs | `docs/walkthroughs/` |
| Templates | `docs/templates/` |
