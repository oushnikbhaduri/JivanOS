# ADR-0008: In-App Updates

> **Document Focus:** In-App Updates  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0013`](../changes/CR-2026-0013-v1.3-in-app-updates.md)  
> **Status:** `Accepted`  

## Context

JivanOS is installed from GitHub, not from an app store, so nothing tells the owner about a new version. Checking needs internet access, which `sad.md` S1 has ruled out so far.

## Decision

Allow internet access for one purpose: reading the public release list of `oushnikbhaduri/JivanOS` and downloading its APK over HTTPS. No account, token, identifier or personal data is sent.

Before installation, the app checks the file's size and SHA-256 value from GitHub, its app ID, a higher version code and the same signing key as the installed app. Android's own installer then does the installation.

This needs `INTERNET`, `REQUEST_INSTALL_PACKAGES` and `UPDATE_PACKAGES_WITHOUT_USER_ACTION`. No library is added.

## Alternatives

- **Open the release page in the browser:** needs no permission, but leaves every step to the owner.
- **Obtainium or an app store:** no code, but depends on another app or on a store's approval.
- **Artha's updater unchanged:** cannot see pre-releases, and forces most updates.

## Consequences

The promise changes from "no internet permission" to "internet only for updates". Android cannot limit the permission to one website, so code review and tests must protect that promise. GitHub can see the phone's internet address during a check, as with any website visit.

Any other use of the network needs its own decision.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0013 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0013 | Accepted by the owner with the authorization of CR-2026-0013. |
