# 0115 – The CI Runs in Three Parallel Jobs

Date: 2026-12-06. Status: accepted. Changes [0095](0095-ci-nightly-on-release-and-manually.md) (how the CI is built, not when it runs).

## Context
One job ran the tests, Android lint, the manual and tool checks and the release bundle one after the other. In the logs of 2026-12-05 the tests took 16–19 minutes, lint 6–7 and the bundle with R8 14–19, so the job stayed barely below its limit of 45 minutes, and the nightly run of 2026-12-05 was cancelled at the limit ([#279](https://github.com/oswin02/HiveDirector/issues/279)). A release waits for the CI of the tagged commit ([ADR 0050](0050-release-waits-for-ci-instead-of-testing-again.md)), so the run time is also the time until a release can be published. `bundleRelease` ran the release variant of lint for all modules once more, although lint had just run.

## Decision
- `ci.yml` has three jobs after `changes`, which run at the same time and have a limit of their own:
  - `test`: `./gradlew test`, the manual check and the tool tests (30 minutes).
  - `lint`: `./gradlew lintDebug --continue` (25 minutes).
  - `bundle`: the unsigned release bundle with R8 and `tools/dex-check.py` (30 minutes). It skips `lintVitalRelease`, because the `lint` job covers the code; the release build still runs it.
- Every job uploads its reports when it fails.
- A new check goes into the job it belongs to; a job that approaches its limit is split, not given more time.

## Alternatives
- **Only raise the limit (for example to 70 minutes):** one line, no extra Actions minutes, but a release keeps waiting as long as now and the run time keeps growing with the code.
- **More memory for R8:** a local run with 4 GB instead of 2 GB spent about as little time in garbage collection (13 s against 15 s), so memory is not the bottleneck.
- **Run the bundle only in the release:** a broken R8 build would show up only after the tag (ADR 0111).

## Consequences
- The CI should take about as long as its slowest job (the bundle) instead of the sum; the first run on GitHub has to confirm this.
- Each job compiles for itself, so the billed Actions minutes of a run rise somewhat.
- The bundle job no longer finds lint errors of the release variant; they show up in the release build.
