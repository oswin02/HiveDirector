# 0007 – Feature Modules From the Start

Date: 2026-10-29. Status: accepted.

## Context
[0005](0005-multi-module-clean-architecture.md) set up `:app`, `:core:model` and `:core:data` and left open when screens should leave `:app`. Splitting later means moving code and fixing dependencies that have already crept in. The project is largely built with AI support, which benefits from boundaries the compiler enforces.

## Decision
Each feature gets its own module (`:feature:<name>`) from its first screen on. Shared theme and components live in `:core:ui`. Feature modules never depend on each other; `:app` wires their navigation graphs together. The module list is in the [architecture](../04-architecture/architecture.md#modules).

## Alternatives
- **Everything in `:app`, split when needed:** fewer modules at first, but boundaries erode and the split gets more expensive the later it happens. Rejected.

## Consequences
- More Gradle modules, kept small by the convention plugins.
- Cross-feature navigation needs typed routes as a public API of each feature.
- Changing one feature recompiles less, and tests of one feature cannot depend on another by accident.
