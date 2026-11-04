# 0031 – Adaptive Navigation with the Material 3 Navigation Suite

Date: 2026-11-02. Status: accepted.

## Context
The app shows its areas (Apiaries, Due, More, later Business; LO-05) in a bottom bar, with a floating scan button on their start screens. On tablets and Chromebooks the bar lies far from the content and the hand ([large screens](../02-features/large-screens.md)). Material 3 recommends a navigation rail from medium width (600 dp). The back stack stays the app's own ([ADR 0018](0018-navigation-3.md)); only how the areas are shown changes.

## Decision
`:app` uses the Material 3 adaptive navigation suite (`NavigationSuiteScaffold`, library `material3-adaptive-navigation-suite` from the Compose BOM). It shows the bottom bar in a compact window and the navigation rail from medium width, chosen from the window size class (LS-01). The scan button moves into the rail's header when the rail is shown (LS-02). The width limit for content (LS-03, LS-04) is one shared composable in `:core:ui`, used by the screens.

## Alternatives
- **Own switch between `NavigationBar` and `NavigationRail`:** no new library, but the window size class, the switch and the insets would be the app's own code, which the navigation suite already provides and keeps current. Rejected.
- **Navigation drawer from expanded width:** more room for labels, but only three or four areas (LO-05), which the rail shows well; a drawer would be one more pattern to test. Rejected.
- **Keep the bottom bar everywhere:** no work, but the content stays stretched and the bar far from the hand on tablets. Rejected.

## Consequences
- One more library from the Compose BOM; `tech-stack-and-build.md` lists it.
- `:app` passes the navigation type itself: the classic bottom bar below 600 dp and the classic navigation rail from 600 dp, not the suite's default short bar and wide rail, so the phone looks as before (LS-01).
- The suite also composes the scan button for the bar's position without placing it; tests pick the displayed one.
- Tests for the navigation and the scan button run at a compact and at a medium width.
- The screenshot test renders tablet sizes for the store (LS-06).
