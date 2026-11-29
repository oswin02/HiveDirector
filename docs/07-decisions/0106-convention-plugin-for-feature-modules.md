# 0106 – A Convention Plugin for Feature Modules

Date: 2026-11-28. Status: accepted. Builds on [ADR 0073](0073-dependency-rules-are-checked-in-the-build.md).

## Context
All feature modules repeated the same three plugins, the namespace and the same three libraries in their build files (audit of 2026-11-28). A change to this common setup had to be made in every module.

## Decision
`build-logic` gets the convention plugin `hivedirector.android.feature`. It applies the library, Compose and Hilt convention plugins, derives the namespace from the module name and adds Navigation 3 (`api`), the Compose lifecycle runtime and the Hilt ViewModel for Compose. The dependencies on other modules (`projects.*`) and the libraries only some features use stay in the build file of the module.

## Alternatives
- **The plugin also adds the module dependencies (`:core:model`, `:core:ui`, `:core:data`, `:core:testing`):** shorter build files, but what a module depends on would be hidden in `build-logic`, and `tools/module-check.py`, which reads the build files, would no longer see it. Rejected.
- **A shared Gradle script applied with `apply(from = …)`:** no plugin to register, but no type-safe accessors and a second way of sharing build configuration. Rejected.
- **Keep the repeated lines:** explicit, but every change to the setup touches every module. Rejected.

## Consequences
- A new feature module needs one plugin line and its own dependencies.
- The module check stays as it is.
