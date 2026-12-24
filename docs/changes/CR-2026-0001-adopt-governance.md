# CR-2026-0001: Adopt Governance and AI Documentation

- **Change ID:** `CR-2026-0001`
- **Date Created:** `2026-12-24`
- **Status:** `Closed`
- **Type:** `Governance`
- **Module Affected:** governance, documentation
- **Directing Developer:** Oushnik Bhaduri (@oushnikbhaduri)
- **AI Agent / Tool:** Claude Opus 5.6 via Claude Code
- **Reviewer:** Not recorded separately
- **Approver:** Oushnik Bhaduri (@oushnikbhaduri), by merging pull request 1
- **Walkthrough:** [Walkthrough](../walkthroughs/20261224-CR-2026-0001-adopt-governance.md)

## 1. Problem and required behaviour

The repository was new and had no rules for AI agents, approvals or records. The owner asked for the governance and AI documentation approach he already uses in another project.

## 2. Scope and exclusions

**Included:** agent instructions, rules, workflows, tool pointers, architecture, policy, roadmap, decisions, templates, records and an automated documentation checker.

**Excluded:** app code, a licence and private details from the other project.

## 3. Acceptance criteria

- [x] One entry point serves every AI tool.
- [x] Rules and workflows fit an offline Android app with one owner.
- [x] App code cannot properly begin without an authorized CR.
- [x] The documentation checker passes locally.
- [x] The owner merged the pull request.

## 4. Readiness review

- **Verdict:** `READY WITH ASSUMPTIONS`
- The reference project has no `.claude` or `.gemini` folder, so small pointers were created here.
- Server, database-role and team rules were replaced with Android, privacy and single-owner rules.

## 5. Authorization

The owner asked in conversation on 2026-12-24 for "the same governance and AI documentation and work documentation policy here". This authorizes writing the documents. His merge is their acceptance.

## 6. Risks and rollback

The main risk is too much process for one person. Rules can be simplified through a later CR. Reverting the pull request removes everything.

## 7. Documentation impact

All governed documents are new. ADR-0001 records the decision, and ADR-0002 records the earlier Kotlin choice.

## 8. Deviation disclosed

Before the owner asked for this governance, the agent had started an early draft of the v0.1 app in its private workspace. Work stopped when the authorization rule was found. The draft is not committed or pushed. Its handling is part of CR-2026-0002.
