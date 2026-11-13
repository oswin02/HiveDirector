# 0073 – The Dependency Rules Are Checked in the Build

Date: 2026-11-13. Status: accepted. Extends [ADR 0005](0005-multi-module-clean-architecture.md) and [ADR 0007](0007-feature-modules-from-the-start.md).

## Context
The module rules of the [architecture](../04-architecture/architecture.md) were only written down. A review of M25 found them kept, but nothing would have stopped a slip: only the rule for the business modules (BU-03) was checked by a script. At the same time features copied code that more than one of them needs (sharing a file, drawing a PDF), and the rule for what features may take from `:core:data` was stricter than the code: all features import the `@ComputationDispatcher` qualifier from there.

## Decision
- `python3 tools/module-check.py` checks all dependency rules: feature modules do not depend on each other, beekeeping modules do not depend on business modules, `:core:model` depends on no module and on no Android library and imports no Android class, `:core:ui` and `:core:testing` depend on `:core:model` only, `:core:testing` is used only by tests, and features import from `:core:data` only its package `…core.data.di`. Its tests run with the other tests of `tools/` and in the milestone check.
- Hilt qualifiers and modules are the wiring that `:core:data` offers features; they are allowed. Everything else in `:core:data` stays behind the interfaces of `:core:model`.
- What more than one feature needs is written once in `:core:ui` (sharing a file, attachments through one provider, pages of text as PDF).

## Alternatives
- **Move the qualifier to `:core:model`:** it would need `javax.inject` there, and the module would no longer be free of libraries besides Kotlin, coroutines and serialization. Rejected.
- **A Gradle plugin or Konsist test:** stronger, but a new dependency for rules a short script checks offline. Rejected for now.
- **Keep the rules as text:** that is how the slips of M25 stayed unnoticed. Rejected.

## Consequences
- A broken rule fails the build checks instead of being found in a review.
- A new module type or a new allowed import needs a change of the rule, the script and its test together.
