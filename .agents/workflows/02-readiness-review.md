# Workflow 02: Readiness Review

## Step 1: Check six dimensions

1. **Requirements:** are behaviour, edge cases and acceptance criteria clear?
2. **Architecture:** does it respect the layers and forbidden patterns in Rule 01?
3. **Data:** does it change stored data, the backup format or a migration?
4. **Privacy and permissions:** does it need a new permission, secret or data flow?
5. **Tests:** which automated and phone tests will prove it?
6. **Documentation:** which records change, and is an ADR needed?

## Step 2: Give one verdict

| Verdict | Meaning |
|---|---|
| `READY` | Nothing important is unclear |
| `READY WITH ASSUMPTIONS` | Small assumptions are written in the CR |
| `NEEDS CLARIFICATION` | Ask the owner before continuing |
| `BLOCKED` | A rule, missing decision or environment prevents the work |

## Step 3: Record it and stop

Record the review in the CR and set it to `Ready for Work`. Then stop until the owner explicitly authorizes that CR. Record his authorization in the CR before starting Workflow 04.
