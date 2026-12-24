# `.agents/`: Agent Policy Index

## Policy hierarchy

1. `sad.md`: architecture. Agent rules cannot override it.
2. `AGENTS.md`: the entry point for every task
3. `.agents/rules/`: what must always be true
4. `.agents/workflows/`: how to do each kind of work
5. `docs/`: requirements, contracts, decisions, Change Records and walkthroughs
6. `docs/templates/`: the starting point for each kind of record

`CLAUDE.md`, `GEMINI.md`, `.claude/`, `.gemini/` and `.github/copilot-instructions.md` only point each tool to these files. They never hold rules of their own.

## Rules

| File | Scope |
|---|---|
| `00-core-principles.md` | Principles behind every other rule |
| `01-architecture-and-boundaries.md` | Layers, modules and dependencies |
| `02-security-and-privacy.md` | Personal data, permissions and keys |
| `03-database-and-migrations.md` | Stored data, transactions and migrations |
| `04-module-and-backup-contracts.md` | Module interfaces and the backup format |
| `05-testing-and-verification.md` | Tests and honest evidence |
| `06-documentation-and-traceability.md` | Change Records, versions and attribution |
| `07-git-and-change-control.md` | Branches, commits, reviews and releases |
| `08-agent-conduct-and-reporting.md` | Truthful reporting, scope and handoff |
| `09-ui-and-accessibility.md` | Design standards |

## Workflows

| File | Purpose |
|---|---|
| `01-start-or-resume-task.md` | Orient, find the CR and set the scope |
| `02-readiness-review.md` | Assess before coding, then stop |
| `03-start-new-module.md` | Give a module its documents and structure |
| `04-implement-approved-change.md` | Build an authorized change |
| `05-review-change.md` | Inspect the difference before review |
| `06-reconcile-and-close-change.md` | Match records to reality and close |
| `07-emergency-hotfix.md` | Contain data loss or a serious fault |

## Maintenance

Add a rule only when a real problem justifies it. Resolve conflicting rules instead of adding a third.
