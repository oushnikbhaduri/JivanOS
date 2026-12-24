# Walkthrough: CR-2026-0001 Adopt Governance and AI Documentation

- **Date:** `2026-12-24`
- **Status:** `Complete`, pending owner review

## Human and AI Attribution

- **Human Requester / Directing Developer:** Oushnik Bhaduri (@oushnikbhaduri)
- **Identity Verification Source:** GitHub owner of this repository; name from the owner's existing project records
- **AI Agent / Tool:** Claude Opus 5.6 via Claude Code
- **Implementation Responsibility:** AI-generated under human direction
- **Human Reviewer:** Pending
- **Acceptance Authority:** Pending
- **Related Pull Request:** Opened from branch `docs/CR-2026-0001-adopt-governance`
- **Related Commit(s):** See the pull request

## 1. Objective

Give JivanOS the same kind of governance the owner uses in his existing project, fitted to an offline Android app with one owner.

## 2. Changes

- `AGENTS.md`, ten rules and seven workflows
- Pointers for Claude, Gemini and Copilot, with no rules of their own
- Architecture, change policy, roadmap and three decision records
- Proposed Karya specifications and CR-2026-0002
- Nine templates and a pull request template
- A documentation checker, a pre-commit hook and a GitHub Actions check

## 3. Verification: exact commands and results

`python3 tools/verify_documentation.py`

```
Checked 49 documents: 0 errors
```

The checker was also run on temporary copies with one deliberate mistake each. It rejected every copy:

```
Broken link: exit 1, ERROR README.md: broken link: sadx.md
Version not bumped in history: exit 1, ERROR sad.md: metadata does not match the last Revision History row
CR status differs from index: exit 1, ERROR docs/changes/CR-2026-0002-v0.1-foundation-and-karya.md: status 'Tested' needs a walkthrough link
CR not in index: exit 1, ERROR docs/changes/CR-2026-0002-v0.1-foundation-and-karya.md: status is 'Ready for Work', but the index says None
Attribution removed: exit 1, ERROR docs/walkthroughs/20261224-CR-2026-0001-adopt-governance.md: missing attribution: Human Reviewer
Imported rule missing: exit 1, ERROR CLAUDE.md: imported file is missing: .agents/rules/02-security-and-privacy.md
```

The hosted GitHub Actions result is shown on the pull request.

## 4. Documentation reconciled

All documents are new. The index, CR and this walkthrough agree.

## 5. Incomplete or deferred

- Owner review, acceptance and merge
- App build checks, planned in CR-2026-0002
- A licence, which is the owner's decision
