# Rule 03: Database and Migrations

> Authority: `sad.md` Section 5

- Every synchronizable record has a UUID, `createdAt`, `updatedAt` and `deletedAt`.
- Deleting sets `deletedAt`. Permanent removal is a separate, explicit action.
- Times are UTC milliseconds. Calendar days are ISO dates without a time zone.
- An operation that touches several rows runs in one transaction.
- Every schema change raises the database version and has a migration tested with existing data.
- Destructive migration fallback is forbidden.
- Room's exported schema files are committed.
- Restoring a backup replaces everything or changes nothing.
