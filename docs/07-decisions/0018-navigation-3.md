# 0018 – Navigation 3 for Screen Navigation

Date: 2026-10-31. Status: accepted.

## Context
The app needs a bottom bar with four tabs, a scan button and navigation between screens of different feature modules ([0007](0007-feature-modules-from-the-start.md)). Each tab keeps its own history. Tests run without an emulator, and Compose UI tests exist only for the MVP flows, so the navigation logic has to be testable on the JVM.

## Decision
Navigation 3 (`androidx.navigation3`). The back stack is a plain list of route objects owned by the app (`AppBackStack` in `:app`), and `NavDisplay` shows its last entry. Routes are Kotlin objects or data classes implementing `NavKey`. Feature modules expose their routes and an entry builder; `:app` wires them together and owns the back stack.

## Alternatives
- **Navigation Compose 2 with type-safe routes:** established and well documented, but the back stack lives inside the `NavController`. Tab switching and back behaviour could only be tested with Compose UI tests. Rejected.
- **Own navigation without a library:** full control, but no animations, predictive back or entry-scoped state. Rejected.

## Consequences
- Tab switching, re-selecting a tab, back and the scan button are tested as plain Kotlin.
- The back stack survives configuration changes in a ViewModel. It does not survive process death yet; this can be added with serializable routes when needed.
- Feature modules depend on `navigation3-runtime` for `NavKey` and the entry builder.
