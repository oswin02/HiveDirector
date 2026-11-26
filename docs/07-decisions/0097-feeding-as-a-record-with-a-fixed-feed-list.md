# 0097 – Feeding as a Record with a Fixed Feed List

Date: 2026-11-26. Status: accepted.

## Context
Feeding was written in a task or in the notes (EXT-20). The owner wants to see what each colony was fed, how much in a year, and to feed many colonies in one go with a template. Open in the backlog: which feeds and units are offered, and whether a feeding moves reminders.

## Decision
- Feeding is a record of the colony of its own (`Feeding`), recorded from a button among the actions of the colony detail, like combs and boxes ([ADR 0084](0084-combs-and-boxes-as-a-record-of-the-colony.md)).
- The feed is chosen from a fixed list (sugar syrup 1:1, sugar syrup 3:2, invert syrup, fondant, honey, pollen substitute, other) with an optional text for the product.
- The unit follows from the feed: litres for the liquids, kilograms for the rest; only "other" lets the beekeeper choose. The amount is optional.
- A feeding does not move the next inspection. A switch in the form, off by default, creates an ordinary task "Feed again".
- The colony detail shows the totals per calendar year, one sum per unit; the list of feedings shows them per feed.
- A template kind `FEEDING` makes quick actions, selected colonies and scanning work without a mode of their own.

## Alternatives
- **Free text only, like the product of a treatment:** flexible, but totals work only for texts written the same way. Rejected (owner, 2026-11-26).
- **A list of feeds kept by the beekeeper in the settings, synced:** fits every operation, but needs a record kind, screens and sync rules of its own. Rejected.
- **Always kilograms, or a unit chosen per feeding:** one sum per colony, but beekeepers measure syrup in litres; a free unit allows the same feed in two units. Rejected.
- **A bee year from August:** autumn and spring feeding of one winter would count together, but needs a start month and differs from every other total of the app. Rejected for the calendar year.

## Consequences
- A new table, a new array in the sync file (format 26) and new template columns (database version 26).
- The colony history, "Recent" and the actions of the colony detail name the new record (HM-42, HM-44, HM-45); templates get a fourth kind (TP-01).
- Booking the feed out of the stock stays open; the fixed list makes a later link to the stock kind "feed" (ST-02) possible.
