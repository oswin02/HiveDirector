# 0116 – Tests Have a Time Limit, and Compose Tests Never Block the Main Thread

Date: 2026-12-06. Status: accepted.

## Context
In the repository check of 2026-12-04 ([#274](https://github.com/oswin02/HiveDirector/issues/274)) a deadlock in a test hung a coverage run for about an hour: `AreasTest` called `runBlocking` on the main thread, which the app started by the Compose rule also needs for its first read of the settings ([#272](https://github.com/oswin02/HiveDirector/issues/272)). Gradle sets no limit for tests; in the CI only the job limit applies ([ADR 0115](0115-ci-in-three-parallel-jobs.md)).

## Decision
- Every `Test` task has a **time limit of 20 minutes**, set once in `build-logic` (`configureUnitTesting`). The slowest module needs well below that; the limit only has to turn a hang into a failure long before the job limit of 30 minutes.
- In a test class that uses a Compose rule (`createComposeRule`, `createAndroidComposeRule`) there is **no `runBlocking`**. Test data is written with `composeRule.seed { … }`, which runs the main thread's queue meanwhile.
- `tools/compose-blocking-check.py` lists violations of that rule. The CI runs it in the `test` job, and its tool test also runs it against the repository.

## Alternatives
- **A limit per test (JUnit `@Timeout`, `junit.jupiter.execution.timeout.default`):** a hung test would be named, but it does not apply to the JUnit 4 runner that Robolectric uses, and a blocked main thread is not always interruptible.
- **Only the job limit of the CI:** nothing to build, but a hang costs the whole job time and shows no test name.
- **Forbid `runBlocking` in all tests:** many JVM tests use it harmlessly without a main thread.

## Consequences
- A hanging test task fails after 20 minutes with Gradle's timeout message. The limit may need to rise if a module grows beyond it; that is a change of this record.
- A check by text cannot see a `runBlocking` hidden in a helper of another file.
