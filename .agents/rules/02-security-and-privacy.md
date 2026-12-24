# Rule 02: Security and Privacy

> Authority: `sad.md` Section 6

## 1. Personal data

- Data stays on the device. No analytics, crash upload or background transfer.
- Android cloud backup stays off for app data.
- Never log task titles, notes, journal text, habits or app usage.
- Tests, screenshots and examples use invented data.

## 2. Permissions

- Each new Android permission needs a decision record.
- Ask for a sensitive permission only when its feature is used, and explain why first.
- The app keeps working when a permission is denied or removed.
- Never promise that app blocking works on every phone.

## 3. Keys and secrets

- Signing keys, passwords and tokens never enter the repository, logs, issues or chat.
- Release signing reads encrypted GitHub secrets. The owner keeps a separate safe copy of the key.

## 4. Untrusted input

Treat an imported file as untrusted. Validate it fully before changing stored data.
