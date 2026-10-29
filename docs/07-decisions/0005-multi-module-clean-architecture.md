# 0005 – Multi-Module Build With a Pure Kotlin Domain

Date: 2026-10-19. Status: accepted.

## Context
The project is developed test-first, and most logic (merge, due dates, QR format, label layout) must be testable on the plain JVM without an emulator. The repository is meant to stay clean as it grows, and parts of it are written by AI systems that benefit from enforced boundaries.

## Decision
- Gradle multi-module build: `:app`, `:core:model` (pure Kotlin/JVM), `:core:data` (Android library).
- Shared build configuration in convention plugins under `build-logic/`, versions in a version catalog.
- Dependencies point inwards only. `:core:model` has no Android dependencies, so the compiler enforces that domain logic stays JVM-testable.
- Hilt for dependency injection.

Details: [architecture](../04-architecture/architecture.md), [tech stack and build](../04-architecture/tech-stack-and-build.md).

## Alternatives
- **Single module with packages:** simpler build, but boundaries are only conventions and Android types leak into business logic easily. Rejected.
- **Kotlin Multiplatform:** would allow iOS later, but adds complexity without a current need. Rejected for now.
- **Manual DI or Koin:** Hilt is the Android standard with good test support. Hilt chosen.

## Consequences
- More build files, kept small by convention plugins.
- Feature modules can be split off without changing the domain. [0007](0007-feature-modules-from-the-start.md) decides to do this from the first screen on.
