# Feature – Large Screens

As of: 2026-11-28. Status: binding. Agreed with the project owner on 2026-11-02 for milestone M14, after the layout check on tablet and Chromebook sizes for 0.10.0.

HiveDirector is built for the phone at the hive, but it also runs on tablets and Chromebooks, for example for the paperwork at home. Up to 0.10.0 every screen stretches over the full width there: fields and buttons up to 1280 dp wide, amounts far from their names, the bottom bar far from the content. This spec makes the app fit large screens without changing how it works on the phone. The navigation decision is [ADR 0031](../07-decisions/0031-adaptive-navigation-suite.md).

Window widths follow Android's window size classes: compact below 600 dp, medium from 600 dp, expanded from 840 dp.

## User Stories
- As a beekeeper with a tablet, I reach the areas with my thumb from the side, without reaching down across the screen.
- As a beekeeper at the Chromebook, I read lists and fill in forms at a width that is easy to read, also in a wide window.
- As a beekeeper, I find HiveDirector on Google Play for my tablet, with pictures of how it looks there.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| LS-01 | In a compact window the areas are in the bottom bar, as before (LO-05). From medium width they are in a navigation rail at the left edge, with the same icons, labels, order and behaviour (tapping the active area returns to its start screen, the dot on "More" for unread sync notices); the switch of "Bees" sits at the top of its screen in both. |
| LS-02 | With the navigation rail, the scan button sits at the top of the rail and is shown on the start screens of the areas, on the colony list of an apiary, where hives are scanned most, *(added 2026-11-28)* and on the colony detail and the hive detail, to go on to the next hive without going back, like the floating scan button in a compact window. In a compact window, messages of these screens, e.g. with "Undo" (TP-11), appear above the floating scan button, so it does not cover them. *(added 2026-12-13)* |
| LS-03 | Lists, forms, detail pages, the settings and "About" use at most 640 dp of width, centred in the space next to the navigation; the top bars span the full width. In a compact window nothing changes. |
| LS-04 | The preview of the label page uses at most 840 dp of width, so the labels keep their proportions and the page stays readable. |
| LS-05 | Changing the window size, e.g. by turning a tablet, resizing a Chromebook window or using split screen, keeps the open area, the open screen, its history and what was entered but not saved. |
| LS-06 | The store listing has screenshots for 7-inch and 10-inch tablets in German and English, rendered like the phone screenshots ([ADR 0020](../07-decisions/0020-screenshots-per-release.md)). |

## Out of Scope
- List and detail side by side (e.g. the colony list next to the open colony); a later step when beekeepers ask for it
- Keyboard shortcuts and mouse hover effects on Chromebooks beyond what Android offers by itself
- Other layouts for the phone in landscape (compact height); they stay as they are
