# HiveDirector – Testing Strategy

As of: 2026-11-13. Status: binding for the rules taken from the [requirements](../01-product/requirements.md#test-driven-development-tdd); the rest is draft.

## Workflow
- Strict test-driven development: red, green, refactor.
- A test that did not fail first does not count.
- Every acceptance criterion in [`02-features/`](../02-features/) gets at least one test that names its ID, e.g. `` fun `HM-11 hive number with pipe is rejected`() `` or a comment `// HM-11`.
- A work step is done only when `./gradlew test` passes.
- No test needs an emulator or a device.
- Every test task has a time limit of 20 minutes, set once in `build-logic` ([ADR 0116](../07-decisions/0116-time-limit-for-tests.md)).
- A test class with a Compose rule never uses `runBlocking`: it blocks the main thread that the app needs. Test data goes in with `composeRule.seed { … }`. `python3 tools/compose-blocking-check.py` lists violations; the CI runs it in the `test` job.

## Test Types per Layer
| What | Where | How |
|---|---|---|
| Business logic: validation, due dates, intervals, queen colour, QR format, label layout, merge, sync file codec | `:core:model` `src/test` | JUnit 6 on the plain JVM. Time via a fixed `Clock`, IDs via a fake `IdGenerator`. |
| Room queries, transactions, cascades | `:core:data` `src/test` | Robolectric with an in-memory Room database |
| Room migrations | `:core:data` `src/test` | Robolectric with `MigrationTestHelper` against the exported schema of the old version. One test per migration. |
| Fakes against Room | `:core:data` `src/test` (`…core.data.contract`) | One contract class per repository kind with the cases of the spec; one subclass runs it against the fake, one against the Room repository ([ADR 0120](../07-decisions/0120-contract-tests-for-fakes-and-room-repositories.md)) |
| Sync run | `:core:data` `src/test` | Robolectric, in-memory database, fake sync file (in memory). Never real cloud storage. |
| Speed with a large operation | `:feature:hives`, `:feature:reminders`, `:core:data` `src/test` | The reference data of [large operations](../02-features/large-operations.md) (`ReferenceData` in `:core:testing`): lists under 300 ms, a sync without changes under 2 s, the main sync file under 4 MB and a year file under 2 MB with ten years; the fastest of several runs counts (LO-01–LO-03) |
| ViewModels | `:feature:*` `src/test` | JUnit 6, fakes for repositories, Turbine for `StateFlow`, `kotlinx-coroutines-test` |
| MVP flows | `:feature:*` `src/test` (cross-feature flows in `:app` `src/test`) | Compose UI tests on Robolectric, introduced together with the screen: create a colony, record an inspection, set a task, print labels |
| What a screen or component shows, where no ViewModel test can check it: colours, title bars, permission explanations | owning module `src/test` | Small Compose UI tests on Robolectric, e.g. `AppTopBarTest`, `QueenBadgeTest`, `PermissionExplanationTest` ([#74](https://github.com/oswin02/HiveDirector/issues/74)) |
| Screenshots for the README and the store | `:app` `src/test` (`ScreenshotTest`) | Roborazzi on Robolectric: the real app with fixed sample data, German and English. `./gradlew test` only renders; `./gradlew recordScreenshots` writes `docs/screenshots/<language>/<device>/` at the end of a milestone ([ADR 0020](../07-decisions/0020-screenshots-per-release.md), [ADR 0124](../07-decisions/0124-screenshot-folders.md)) and copies the store selection to `fastlane/metadata/android/<locale>/images/`: `phoneScreenshots/` at 1080 × 2160 pixels, `sevenInchScreenshots/` and `tenInchScreenshots/` from tablet windows of 600 × 960 and 800 × 1280 dp (LS-06, [ADR 0028](../07-decisions/0028-play-upload-by-hand.md)) |
| Platform wrappers (alarms, PDF, scanner) | owning `:feature:*` `src/test` | Robolectric where possible; the logic they call is already covered in `:core:model` |

## Test Doubles
- Test doubles are hand-written fakes, for repositories, `Clock`, `IdGenerator` and the sync file. There is no mocking library.
- A fake with business rules has a contract test that runs the same cases against the fake and the Room repository ([ADR 0120](../07-decisions/0120-contract-tests-for-fakes-and-room-repositories.md)). Done: apiaries, colonies, hives, tasks, Körung results, inspections, queens, stock (items and bookings), honey stock (corrections), harvest (batches and entries), Varroa tests, colony formations (without hive, queen and tasks), rearing series, bookings with their stock booking, products, customers, sales. Not covered: fakes that only hold settings or files and the small list fakes without rules of their own.
- Fakes live next to the tests that use them. When two modules need the same fake, it moves to `:core:testing` (repository fakes, test data, `MainDispatcherExtension`). A fake that the tests of `:core:model` need too (weather source, weather cache, error log) lies in the test fixtures of `:core:model` (`src/testFixtures`, package `core.testing`), because `:core:model` depends on no other module; `:core:testing` passes them on.

## Mandatory Test Lists
These lists are minimum coverage. They come from the specification documents.

- Merge, sync file and sync run: see [sync format – tests](../04-architecture/sync-format.md#tests).
- QR code: generate and parse round trip for hives and containers; rejection of another host or path, an invalid UUID, a missing number or name, the old format `HD|…` and empty text (QR-01–03, QR-42).
- Label layout: labels per row and column for several sizes, positions for the default page, multi-page, layout that does not fit, labels edge to edge (QR-11, QR-14, QR-15, QR-17).
- Due dates: interval override, season default at period boundaries, no inspection yet, no placement, non-active colony (RM-01–04).
- Withdrawal end: start date plus days, end date plus days, zero days (RM-12).
- Queen colour: one test per final digit (HM-23).
- Placement: move in one transaction, second open placement rejected, closing on status change (HM-24, HM-30–32).
- Deleting: cascades and tombstones as described in the [data model](../03-domain/data-model.md#deleting).

## Coverage
Measured on demand, not in every build ([ADR 0065](../07-decisions/0065-coverage-with-jacoco-on-demand.md)):

- `./gradlew coverageReport -Pcoverage` runs the JVM and Robolectric tests with JaCoCo and writes a report per module to `build/reports/coverage/`; `python3 tools/coverage-summary.py` prints line and branch coverage per module.
- `python3 tools/module-check.py` fails when a dependency rule of the architecture is broken (BU-03, [ADR 0073](../07-decisions/0073-dependency-rules-are-checked-in-the-build.md)); its tests run with the others of `tools/`.
- `python3 tools/file-size-check.py` fails when a file in `core/data/src/main` is longer than 400 lines ([ADR 0119](../07-decisions/0119-database-files-split-by-subject-area.md)); the CI runs it in the `test` job.
- `python3 tools/criteria-check.py` lists the acceptance criteria without a test named with their ID, and IDs in tests that no document has. The CI runs it in the `test` job and fails when it lists a problem; the tool tests also run it against the repository.
- No threshold fails the build. At the end of a milestone, uncovered business logic in `core/model`, `core/data` and the ViewModels gets a test or an issue; screens are covered by the flow tests and the screenshot test.

## Naming and Layout
- Test classes mirror the class under test: `QrCodeTest` for `QrCode`.
- Test names are sentences in backticks and start with the criterion ID where one exists.
- One behaviour per test. Arrange, act, assert, separated by blank lines.
