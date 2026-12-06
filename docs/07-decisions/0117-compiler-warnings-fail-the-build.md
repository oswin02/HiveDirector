# 0117 – Compiler Warnings Fail the Build

Date: 2026-12-06. Status: accepted.

## Context
The milestone check before 0.37.0 and the repository check of 2026-12-04 ([#256](https://github.com/oswin02/HiveDirector/issues/256)) found 95 Kotlin compiler warnings, most of them in tests. Nobody reads warnings in a green build, so they pile up and hide new ones. A task that comes from the build cache prints no warnings, so a warning is easy to miss locally and shows only in a clean build such as the CI.

## Decision
- The Kotlin compiler treats **every warning as an error** (`allWarningsAsErrors`), for main and test sources of every module. It is set once in `build-logic` (`configureKotlinJvmTarget`). The setting is part of the compiler arguments, so it is part of the build cache key and no cached result can hide a warning.
- A warning is removed by fixing its cause. Where a warning is meant (for example a deliberate unchecked cast), a narrow `@Suppress` with a comment says why.
- Test compilations opt in to `kotlinx.coroutines.ExperimentalCoroutinesApi` once, in `build-logic` (`-opt-in`), because the test scheduler (`advanceUntilIdle`, `UnconfinedTestDispatcher`, …) only exists as experimental API. Main sources do not get this opt-in; they keep `@OptIn` at the place of use.
- Android lint warnings are not covered: lint keeps failing only on errors ([tech stack and build](../04-architecture/tech-stack-and-build.md)).

## Alternatives
- **Only report warnings:** nothing to build, but the 95 warnings show that it does not keep the code clean.
- **`@OptIn` on every test class:** explicit, but it repeats the same line in dozens of files and a new test class gets the warning again.
- **Warnings as errors only in the CI:** a local build would be green and the CI red.

## Consequences
- A new warning fails the build in the module where it appears. A newer Kotlin or AGP version can add warnings and so needs a fix with the upgrade.
- Warnings of the Android SDK or of a library (deprecations) must be fixed or suppressed narrowly.
