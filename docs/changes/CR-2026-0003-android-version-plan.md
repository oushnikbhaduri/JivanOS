# CR-2026-0003: Android Version Plan and Consecutive Delivery

- **Change ID:** `CR-2026-0003`
- **Date Created:** `2026-12-24`
- **Status:** `Implemented`
- **Type:** `Governance`
- **Module Affected:** governance, roadmap
- **Directing Developer:** Oushnik Bhaduri (@oushnikbhaduri)
- **AI Agent / Tool:** Claude Opus 5.6 via Claude Code
- **Reviewer:** Pending
- **Approver:** Pending
- **Walkthrough:** [Walkthrough](../walkthroughs/20261224-CR-2026-0003-android-version-plan.md)

## 1. Problem and required behaviour

The owner asked for all planned offline Android versions to be built and released one by one, with approvals requested together. The roadmap currently waits for a phone test after each version.

## 2. Scope and exclusions

**Included:**

- Proposed CRs for v0.2 to v1.2
- Proposed module documents and decision records
- A consecutive delivery rule in the roadmap
- Signing key instructions
- A pre-release rule in Rule 07, and a release workflow that always marks new versions as pre-releases
- Closing CR-2026-0001 after its merge

**Excluded:** Kotlin app code, v2.0 server sync, and v2.1 desktop apps.

## 3. Acceptance criteria

- [x] Every planned Android feature belongs to one CR.
- [x] Each new permission has a decision record.
- [x] The documentation checker passes.

## 4. Readiness review

| Dimension | Finding |
|---|---|
| Requirements | Defined above and in the linked module documents |
| Architecture | Follows `sad.md` layers and module boundaries |
| Data | None changed |
| Privacy and permissions | None added. Future permissions are only proposed |
| Tests | Documentation checker |
| Documentation | Roadmap, runbook, six module folders, four ADRs and the indexes |

**Assumptions:**

- "Until the Windows and Linux application" means up to v1.2. v2.0 needs a server, so it is not an offline version.

**Verdict:** `READY WITH ASSUMPTIONS`

## 5. Authorization

The owner asked in conversation on 2026-12-24: "build one by one all of it version wise and release it version wise. If any authorization is needed from me, you can ask me and I can authorize that". This authorizes preparing these proposals. It does not authorize CR-2026-0004 to CR-2026-0012, which he will be asked about by number.

## 6. Implementation plan

1. Assign every planned Android feature to a version.
2. Write the proposed specifications, decisions and CRs.
3. Run the documentation checker and open a pull request.
4. Ask the owner to authorize the versions.

## 7. Risks and rollback

Building ahead of phone tests means a fault in an early version may be found late. Small pull requests, automated tests and migration tests reduce this risk. Reverting this change restores the earlier roadmap.

## 8. Documentation impact

Roadmap, runbook, six module folders, four ADRs and the indexes
