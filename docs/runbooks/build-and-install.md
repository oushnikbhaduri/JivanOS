# Build and Install

> **Document Focus:** Building, testing and installing JivanOS  
> **Authority:** [`sad.md`](../../sad.md) Section 7  
> **Current Version:** `v1.0.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0002`](../changes/CR-2026-0002-v0.1-foundation-and-karya.md)  
> **Status:** `Active`  

## 1. Build on a computer

You need JDK 21 and the Android SDK with platform 37. Android Studio includes both.

```bash
git config core.hooksPath tools/git-hooks
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The trial app is saved in `app/build/outputs/apk/debug/`. Screen pictures are in `app/build/screenshots/`.

## 2. Install a trial build on a phone

1. Sign in to GitHub in the phone's browser.
2. Open the pull request, then **Checks**, **Android** and **Summary**.
3. Download `jivanos-trial-apk` and extract the ZIP file.
4. Open `app-debug.apk` and allow the installation. On Samsung, Auto Blocker may need to be off while installing. Turn it back on afterwards.

The trial app installs beside the real app and keeps separate data. Each trial build can have a different signing key, so remove the old trial first. **Removing it erases its data, so use test tasks only.**

## 3. Phone test for v0.1

- [ ] Add a task from Home, and another in airplane mode
- [ ] Edit dates, priority and subtasks, then save
- [ ] Complete, archive and delete a task, using Undo each time
- [ ] Force-stop the app and restart the phone. The tasks remain.
- [ ] Save a backup, reinstall the trial app and restore the file
- [ ] Try to restore an unrelated file. Nothing changes.
- [ ] Check the screens with the largest system text

## 4. Release signing

The release workflow needs four GitHub secrets: `JIVANOS_KEYSTORE_BASE64`, `JIVANOS_KEYSTORE_PASSWORD`, `JIVANOS_KEY_ALIAS` and `JIVANOS_KEY_PASSWORD`. The owner creates the key and keeps a separate copy. Without the same key, a new version cannot install over the old one.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Initial version. |
