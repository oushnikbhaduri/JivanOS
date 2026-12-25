# Build and Install

> **Document Focus:** Building, testing and installing JivanOS  
> **Authority:** [`sad.md`](../../sad.md) Section 7  
> **Current Version:** `v1.13.0`  
> **Last Updated:** `2026-12-25`  
> **Associated CR:** [`CR-2026-0015`](../changes/CR-2026-0015-v1.5-nidra.md)  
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

### Added in v0.2

- [ ] Update over v0.1, if the signing key allows it. All tasks remain.
- [ ] Add an event with a reminder five minutes away. Lock the phone and wait.
- [ ] In Calendar, tap the bell and send a test reminder
- [ ] Restart the phone before a reminder is due. It still arrives.
- [ ] Refuse notifications. The rest of the app still works.

### Added in v0.3

- [ ] Make a habit, tick it, undo it, and correct yesterday
- [ ] Set a habit reminder a few minutes ahead and lock the phone
- [ ] Repeat a task daily. Finish it and check that tomorrow's is ready
- [ ] Repeat an event weekly, then delete only one day

### Added in v0.4

- [ ] Start a 25 minute session, turn the screen off and wait for the notification
- [ ] Start a session, close the app from recent apps and open it again
- [ ] Turn the phone off until a session should have ended. The app asks what to do.

### Added in v0.5

- [ ] Open Insights, then Screen time, and allow usage access
- [ ] Compare today's total with Digital Wellbeing
- [ ] Set a low limit on one app and use it. A warning arrives, possibly late.
- [ ] Turn usage access off. The rest of the app still works.

### Added in v0.6

- [ ] Make one real goal with two milestones and link a project to it
- [ ] Delete the goal, check that the project is unchanged, then undo

### Added in v0.7

- [ ] Write an intention, close the app at once and open it again
- [ ] Compare one weekly summary with your own count

### Added in v1.0

- [ ] Set a password, save a backup, reinstall the app and restore it
- [ ] Choose a folder for automatic backup and check for a new file the next day
- [ ] Try the main screens with TalkBack

### Added in v1.1

- [ ] Move and resize planned time by holding and dragging
- [ ] Compare the suggested times with your real day

### Added in v1.2

- [ ] Block one harmless app during a short focus session
- [ ] Check that calls, the dialler and settings always open
- [ ] Take away each access while blocking is on, and check that blocking stops
- [ ] Restart the phone during a session
- [ ] Compare battery use for a day with blocking on and off

### Added in v1.3

- [ ] Install one signed release by hand, then update to the next one from the pop-up. All data remains.
- [ ] Tap Later, close the app fully and open it again. The pop-up returns.
- [ ] Open the app in airplane mode. Nothing interrupts you.

### Added in v1.4

- [ ] Update from v1.3, or restore a v1.3 backup. All tasks, habits and settings are still there.
- [ ] Open every page of the left menu.
- [ ] Try three themes in light and dark, then Auto. The theme stays after closing the app.
- [ ] Finish a task, move one on the board, open a card and go back. Every movement is smooth.
- [ ] Turn on **Less animation**. Nothing moves and everything still works.
- [ ] Feel the light vibration on a finished task, then turn it off in Settings.
- [ ] Set your name and find it on Home and in the menu.

### Added in v1.5

- [ ] Tap **I'm going to bed** at night and **I'm awake** in the morning. The times are right.
- [ ] On another night use no button. In the morning the suggestion is close to the real times.
- [ ] Decline a suggestion. It does not come back that day.
- [ ] Add, change and delete a night by hand.
- [ ] Set a bedtime reminder. It comes, and stays silent when you are already in bed.

## 4. Release signing

The release workflow needs four GitHub secrets: `JIVANOS_KEYSTORE_BASE64`, `JIVANOS_KEYSTORE_PASSWORD`, `JIVANOS_KEY_ALIAS` and `JIVANOS_KEY_PASSWORD`. The owner creates the key and keeps a separate copy. Without the same key, a new version cannot install over the old one.

On the owner's computer, with JDK and GitHub CLI installed and signed in, run these commands **outside the repository folder**. Each `gh secret set` without a value asks for it privately.

```bash
keytool -genkeypair -v -keystore jivanos-release.jks -alias jivanos \
  -keyalg RSA -keysize 4096 -validity 10000
base64 < jivanos-release.jks | gh secret set JIVANOS_KEYSTORE_BASE64 --repo oushnikbhaduri/JivanOS
gh secret set JIVANOS_KEYSTORE_PASSWORD --repo oushnikbhaduri/JivanOS
gh secret set JIVANOS_KEY_PASSWORD --repo oushnikbhaduri/JivanOS
gh secret set JIVANOS_KEY_ALIAS --repo oushnikbhaduri/JivanOS --body jivanos
```

`keytool` normally uses one password for both the keystore and the key, so enter the same value twice. Keep `jivanos-release.jks` and its password in two safe places. Never put either in the repository or in chat.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0002 | Initial version. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0003 | Added the steps for creating the signing key. |
| `v1.2.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0004 | Added the phone test for v0.2. |
| `v1.3.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0005 | Added the phone test for v0.3. |
| `v1.4.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0006 | Added the phone test for v0.4. |
| `v1.5.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Added the phone test for v0.5. |
| `v1.6.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0008 | Added the phone test for v0.6. |
| `v1.7.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0009 | Added the phone test for v0.7. |
| `v1.8.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0010 | Added the phone test for v1.0. |
| `v1.9.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0011 | Added the phone test for v1.1. |
| `v1.10.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0012 | Added the phone test for v1.2. |
| `v1.11.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0013 | Added the phone test for v1.3. |
| `v1.12.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0014 | Added the phone test for v1.4. |
| `v1.13.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Added the phone test for v1.5. |
