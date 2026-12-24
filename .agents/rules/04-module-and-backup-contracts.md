# Rule 04: Module and Backup Contracts

> Authority: `sad.md` Sections 4 and 5

- `docs/modules/<name>/contract.md` lists the module's public types, functions and stored data.
- Update the contract before or with the code, never afterwards.
- The backup file states its format name and version.
- A newer app reads every older backup version.
- An older app refuses a newer backup with a clear message and changes nothing.
- Removing or renaming a backup field needs a new format version and a conversion test.
