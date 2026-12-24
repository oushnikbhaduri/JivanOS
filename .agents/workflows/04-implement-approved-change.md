# Workflow 04: Implement an Approved Change

**Before starting:** the CR records the owner's authorization, and its status is `In Implementation`.

1. Create the branch named in Rule 07.
2. Write or update tests for the expected behaviour.
3. Add the schema change and its migration, if any.
4. Build from the inside out: domain, data, ViewModel, then screen.
5. Mark the authorized specifications `Active`.
6. Run every check in `AGENTS.md` Section 6.
7. Commit in small steps with the `Change-Id` trailer.
8. Set the CR to `Implemented`, then `Tested` once evidence exists.

Stop and return to the owner if the scope needs to grow.
