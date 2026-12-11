---
name: financial-lab-e2e
description: Execute and evolve the local end-to-end transfer test for the Financial Lab repository, validating the implemented stages across account-service, transfer-service, wallet-service, and PostgreSQL. Use when asked to run, repeat, diagnose, or incrementally improve this repository's E2E transfer flow.
---

# Financial Lab E2E

Run the transfer flow and report the furthest verified stage. Treat intentionally unfinished downstream behavior as the boundary of the current stage, not as failure of earlier stages.

## Run

1. Confirm the repository contains `settings.gradle.kts`, `account-service`, `transfer-service`, and `wallet-service`.
2. Read `references/stages.md` and inspect the current controllers, DTOs, migrations, and services before selecting the highest supported stage.
3. Run `scripts/run_e2e.sh <repository-root> <stage>`.
4. For an unexpected failure, inspect the generated logs and persisted rows before proposing changes.
5. Report IDs, HTTP result, persisted state, furthest verified stage, and the next missing behavior.

## Evolve

When implementation advances, add or strengthen the next stage in `references/stages.md` and `scripts/run_e2e.sh`. Preserve all established earlier assertions so regressions remain easy to isolate. Never weaken an assertion merely to make a later stage pass.

Use unique test identifiers on every run. Propagate the client idempotency key to the wallet. Start only unhealthy services and stop only processes started by the runner.

Do not reset databases, remove Docker volumes, or delete user data. Clearly identify test records left in local development databases.
