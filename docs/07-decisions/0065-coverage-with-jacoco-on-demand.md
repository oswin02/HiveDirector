# 0065 – Coverage with JaCoCo, on Demand

Date: 2026-11-08. Status: accepted. Extends the [testing strategy](../06-quality/testing-strategy.md).

## Context
Every acceptance criterion has a test named with its ID, and the milestone check looks at that by hand. How much of the code the tests run was never measured, so code without a test could go unnoticed, e.g. a branch of a ViewModel or a mapper.

## Decision
- Line and branch coverage of the JVM and Robolectric tests is measured with JaCoCo, which the Android Gradle plugin and Gradle bring along. The convention plugins switch it on only with `-Pcoverage`, so normal builds and CI stay as fast as they are.
- `./gradlew coverageReport -Pcoverage` runs the tests and writes one XML and HTML report per module; `tools/coverage-summary.py` adds them up per module.
- `tools/criteria-check.py` lists the acceptance criteria without a test named with their ID, and test IDs that no document has.
- There is no coverage threshold that fails the build. The milestone check looks at both reports; gaps in business logic get a test or an issue.

## Alternatives
- **Kover:** the Kotlin coverage tool reads inline functions better, but it is one more plugin whose support for the newest Android Gradle plugin lags behind. Rejected for now.
- **Coverage in every build and in CI:** JaCoCo instruments the classes and slows the Robolectric tests down; the number is needed at a milestone, not at every push. Rejected.
- **A threshold that fails the build:** a percentage invites tests that only raise it; the criteria and a look at the gaps say more. Rejected.

## Consequences
- The milestone check gets a coverage step.
- Generated code (Hilt, Room, Compose) is left out of the numbers.
