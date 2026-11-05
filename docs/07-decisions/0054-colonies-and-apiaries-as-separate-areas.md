# 0054 – Colonies and Apiaries as Separate Areas

Date: 2026-11-05. Status: accepted. Amends [ADR 0033](0033-navigation-by-apiary.md).

## Context
[ADR 0033](0033-navigation-by-apiary.md) gave the bottom bar the areas Apiaries, Due and More, and let "Apiaries" start with the colony list when there is no apiary or exactly one, so a hobby beekeeper sees no extra step. The owner tried it on the phone on 2026-11-05: with one apiary, the area "Apiaries" shows a screen titled "Colonies". The name of the area and the screen do not match, the content of the area changes when the second apiary is added, and the colony list needs two symbols in its top bar (apiaries, hives) to reach what the area is called after.

## Decision
- The bottom bar has the areas **Colonies**, **Apiaries**, **Due** and **More**, and **Business** once the first business module exists (five areas, the most a bottom bar should have). Each area always shows what its name says (LO-05).
- **Colonies** starts with the colony list of all colonies, grouped by apiary, with search and filters (LO-14). **Apiaries** always starts with the apiary overview, also for one or no apiary (LO-15). An apiary opens its colony list with the work at the apiary (WA-05 to WA-12).
- The app opens on the area used last. At the first start it opens on Colonies for up to three apiaries, else on Apiaries (LO-16). The choice is a device setting.
- The hives are listed under More → Hives, and reached from a colony or by scanning. The symbols for apiaries and hives in the top bar of the colony list and the shortcuts "All colonies" and "All hives" in the apiary overview are removed (LO-17).
- Back on the start screen of another area goes to Colonies; back on Colonies leaves the app.

## Alternatives
- **The area renames itself:** "Colonies" with one apiary, "Apiaries" with more. Cheap, but the name jumps when the second apiary comes. Rejected.
- **Always apiary first (ADR 0033 without the shortcut):** a hobby beekeeper with one apiary taps an extra card every time. Rejected.
- **Hives as an area of their own, six areas:** too many for a bottom bar. A hive is the box a colony lives in and is rarely opened by itself. Rejected.

## Consequences
- Five areas once Business exists; the navigation rail from 600 dp lists the same areas (LS-01).
- A hobby beekeeper with two apiaries sees everything in the Colonies area; a large operation starts in Apiaries and finds any colony over the search of Colonies.
- The navigation tests, the screens list and the screenshots change; the store texts mention the areas.
