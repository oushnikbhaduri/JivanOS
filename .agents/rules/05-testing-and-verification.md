# Rule 05: Testing and Verification

> Authority: `sad.md` Section 7

- Domain rules have plain unit tests, including date boundaries.
- Database tests run against a real Room database, not a mock.
- Every migration, backup and restore path has a test.
- Cover empty, invalid and damaged input as well as the normal path.
- A bug fix starts with a test that fails for the right reason.
- Tests never depend on the real clock, order or network.
- Behaviour that only a phone can prove, such as reminders, needs a recorded device test.
- If the environment blocks a check, report **BLOCKED by environment**. Never report it as passed.
