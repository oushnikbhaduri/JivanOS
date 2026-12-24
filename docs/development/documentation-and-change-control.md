# Documentation and Change-Control Policy

> **Document Focus:** How documents and changes are proposed, approved, recorded and closed  
> **Authority:** [`sad.md`](../../sad.md); [ADR-0001](../decisions/ADR-0001-documentation-and-change-control.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0002`](../changes/CR-2026-0002-v0.1-foundation-and-karya.md)  
> **Status:** `Proposed`  

This policy adapts the owner's existing governance model for a small, public, single-owner Android project. It keeps the same authorization gate, records and versioning rules.

## 1. Authority

| Question | Governing document |
|---|---|
| What must the system always respect? | `sad.md` |
| How are changes controlled? | This policy |
| Why was a technical choice made? | `docs/decisions/` |
| What should a module do? | `requirements.md` |
| What does a module expose and store? | `contract.md` |
| What is planned, and in which order? | `development-lifecycle.md` |
| What was changed and proved? | Change Records and walkthroughs |

Code has the lowest authority. If code contradicts an approved specification, the code is wrong until the specification is formally changed.

## 2. Roles

| Role | Held by | Authority |
|---|---|---|
| Owner, architect and directing developer | Oushnik Bhaduri (@oushnikbhaduri) | Authorizes CRs, accepts decisions, merges and releases |
| AI agent | The tool named in each CR | Drafts, implements and tests under direction. Approves nothing. |
| Independent reviewer | Optional | Reviews when the owner invites someone |

With one owner, independent human review is often unavailable. The record must say so instead of implying that it happened.

## 3. What needs a Change Record

| Situation | Action |
|---|---|
| Code, tests, build files or dependencies | CR |
| Specifications, decisions, rules, templates or diagrams | CR |
| New document or a change across several documents | CR |
| Spelling or comment fix in one ungoverned file | Exempt |
| Data loss, privacy leak or app that cannot open | Workflow 07 |

GitHub issues may track daily work, but they never replace a CR.

## 4. Five stages

```mermaid
flowchart LR
    A["1. Draft the CR"] --> B["2. Readiness review"]
    B --> C{"3. Owner authorizes?"}
    C -->|"Yes"| D["4. Implement and test"]
    C -->|"No"| A
    D --> E["5. Review, merge and close"]
```

Status: `Proposed / Planned`

Draft specifications are allowed in stages 1 and 2 when marked `Proposed`. App code is not. Updating a CR's own status and writing its walkthrough do not need another CR.

## 5. Document lifecycles

- **Architecture and policy:** Proposed → Active → Superseded
- **Decisions:** Proposed → Accepted → Superseded, or Rejected
- **Module specifications:** Proposed → Active → Retired
- **Change Records:** Draft → Ready for Work → In Implementation → Implemented → Tested → Reviewed → Closed, or Rejected

The content of an accepted decision or closed CR is not rewritten. Only its status and links change.

## 6. Documentation impact

| Change | ADR | Module documents | Tests | Walkthrough |
|---|:---:|:---:|:---:|:---:|
| Layer, storage or privacy design | Yes | If affected | Yes | Yes |
| New dependency or permission | Yes | If affected | Yes | Yes |
| Module behaviour or data | If significant | Yes | Yes | Yes |
| Documentation or governance only | If policy changes | No | Checker | Yes |

A CR gives a reason for every area marked `None`.

## 7. Enforcement

| Requirement | Check | State |
|---|---|---|
| Links, CR index, attribution and document versions | `tools/verify_documentation.py` | Automated |
| The same check before each commit | `tools/git-hooks/pre-commit` | Automated after setup |
| The same check on pull requests | GitHub Actions | Automated |
| App build, lint and tests | GitHub Actions | Automated |
| Authorization gate | Recorded in the CR | Human |
| Review and acceptance | Pull request | Human |

Automated checks prove structure, not authorization or quality.

## 8. Changing this policy

Use a governance CR. No person or agent may create a private shortcut around it.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0001 | Initial version. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | App build checks are now automated. |
