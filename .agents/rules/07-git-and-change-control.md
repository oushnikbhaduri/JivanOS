# Rule 07: Git and Change Control

## 1. Branches

- `feature/<cr-id>-<slug>`, `fix/<cr-id>-<slug>`, `docs/<cr-id>-<slug>` or `hotfix/<cr-id>-<slug>`
- No direct pushes to `main` and no force-pushes to shared branches

## 2. Commits

Use Conventional Commits with the CR trailer:

```
feat(karya): add quick capture

Change-Id: CR-2026-0002
```

Keep each commit to one purpose.

## 3. Pull requests

Complete the template, link the CR and state the documentation impact. Only the owner merges.

## 4. Releases

- A full release follows the owner's test on his phone and his explicit approval.
- A **pre-release** may be published before that test if the owner approved it by version, the checks passed and it is clearly marked as a pre-release.
- A merged CR is not automatically a release.

## 5. Hooks

Enable the checks once per clone with `git config core.hooksPath tools/git-hooks`. Never use `--no-verify`.
