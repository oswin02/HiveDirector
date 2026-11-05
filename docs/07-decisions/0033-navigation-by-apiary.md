# 0033 – Navigation by Apiary

Date: 2026-11-02. Status: accepted, amended by [ADR 0054](0054-colonies-and-apiaries-as-separate-areas.md). Changes the navigation structure of [screens and navigation](../05-ui/screens-and-navigation.md).

## Context
The bottom bar had four areas: Colonies, Hives, Due and More. A professional operation thinks in apiaries: it plans the week by apiary, drives to one, and works through its hives. With 100 apiaries, 1500 hives and 1000 colonies, flat lists of colonies or hives give no overview ([large operations](../02-features/large-operations.md)). A business area (logbook, stock, sales, finances) will need its own place too.

## Decision
The bottom bar has the areas **Apiaries**, **Due** and **More**, and **Business** once the first business module exists (LO-05). "Apiaries" starts with the apiary overview (LO-04), from which the colonies and the hives of an apiary, and all colonies and all hives, are reached. With no apiary or exactly one, it starts with the colony list, so a hobby beekeeper sees no extra step. The scan button stays on the start screens.

## Alternatives
- **Keep Colonies and Hives as areas and add Apiaries:** five areas plus Business, too many for a bottom bar, and three ways to the same colony. Rejected.
- **Keep the four areas and put Business under More:** no change for small beekeepers, but no apiary-first view and the business modules buried in a menu. Rejected.

## Consequences
- The screen list and the navigation tests change; the colony list and hive list become screens of "Apiaries".
- The screenshots and the store texts show the new structure.
