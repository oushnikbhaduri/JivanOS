# Rule 06: Documentation and Traceability

> Authority: `docs/development/documentation-and-change-control.md`

## 1. Change Records

Every material change needs a CR at `docs/changes/CR-YYYY-NNNN-slug.md`. The only exemption is a spelling, grammar or comment fix in one file outside the governed documents.

## 2. Keep specifications current

When behaviour changes, update the module's `requirements.md`, `contract.md` and `changelog.md` in the same pull request.

## 3. Decision records

An ADR is required for a new dependency, permission, network use, module, storage design, layer change or encryption choice.

## 4. Lifecycle states

```
Draft → Ready for Work → In Implementation → Implemented → Tested → Reviewed → Closed
```

Never report one state as another.

## 5. Governed documents

`sad.md` and Markdown files in `docs/architecture/`, `docs/decisions/`, `docs/development/`, `docs/modules/`, `docs/reviews/`, `docs/runbooks/` and `docs/templates/` carry a metadata block and a Revision History table. Index and changelog files are exempt.

Any edit, even one word, must:

1. Raise the version: PATCH for wording, MINOR for additions, MAJOR for a changed meaning.
2. Update `Last Updated` and `Associated CR`.
3. Add a Revision History row.

## 6. Walkthroughs and attribution

Each implemented CR has a walkthrough with exact commands, results and open issues. It names the directing developer, the AI tool and model, the reviewer and the acceptance authority.

- Directing an agent does not mean the person wrote, checked or accepted the work.
- Never guess a person's identity. Write `Pending Direct Confirmation`.
- Review and acceptance stay `Pending` until they happen.
