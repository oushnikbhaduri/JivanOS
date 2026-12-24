# ADR-0006: Backup Encryption

> **Document Focus:** Backup Encryption  
> **Authority:** [`sad.md`](../../sad.md)  
> **Current Version:** `v1.0.1`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0010`](../changes/CR-2026-0010-v1.0-stability-and-encrypted-backup.md)  
> **Status:** `Accepted`  

## Context

Backups hold tasks, journal text and app usage. Their owner must be able to restore them on another phone.

## Decision

Encrypt backups with AES-256-GCM. Derive the key from a password with PBKDF2 and a random salt, using Android's built-in cryptography. Keep the password for automatic backups protected by Android Keystore. Keep reading older, unencrypted backups.

Do not encrypt the live database separately. Android already encrypts phone storage and isolates app data.

## Alternatives

- **Keystore key only:** the backup could not be opened on a new phone.
- **SQLCipher:** adds a dependency and recovery risk for limited extra protection on a locked, modern phone.

## Consequences

A forgotten password cannot be recovered. The app must say this and ask for the password twice.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0010 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0010 | Accepted by the owner with the authorization of CR-2026-0010. |
