# 0040 – The First Scan Sets Up the Hive and Its Colony

Date: 2026-11-04. Status: accepted. Changes QR-25 from [0024](0024-labels-in-advance.md).

## Context
A beekeeper who scans the label of a hive not recorded yet gets the offer to create the hive (QR-25). After saving, the empty hive opened, and it offered no way to put a colony in it. A hive that gets a label usually already holds bees, so the beekeeper had to go to the colony list, create a colony and search the new hive in a list (HM-21): six to eight steps for something the scan already pointed at.

Beekeepers start from either end. Some record the hive first and add the colony when they scan it, others record the colony first, e.g. a swarm or a nucleus, and give it a hive later. Choosing a hive for a colony always meant searching a list, although the label is right in front of them.

## Decision
- The offer of QR-25 also asks what lives in the hive: a new colony (preselected), an existing active colony without a hive (offered only when one exists), or nothing. With a colony, the hive, the colony if new and the placement from today are saved in one transaction, and the colony opens, ready for the inspection (QR-27).
- An empty hive offers "Put in colony": a new colony with this hive chosen, or an existing colony without a hive (HM-39).
- Every hive picker for a colony has a scan button. A free hive is chosen, an unknown label creates the hive and chooses it (HM-40).
- The new colony has no name; it is shown by its hive's number ([0034](0034-colony-known-by-its-hive.md)). Queen year and other fields are added later.

## Alternatives
- **Always create a colony with the hive:** one tap less, but every hive prepared empty would get a colony that has to be deleted again. Rejected.
- **A second dialog after saving the hive ("Is there a colony in it?"):** the same choice, one more screen in the way. Rejected.
- **Only the action on the empty hive:** removes the dead end, but the most common case still takes three steps more than needed. Kept as one of the three parts.
- **Remember the last choice on the device instead of preselecting a new colony:** helps someone who prepares many empty hives, but makes the dialog behave differently from scan to scan. Rejected for now; the preselection can change if beekeepers ask for it.

## Consequences
- The most common case, a new hive that already holds bees, takes a scan and one tap on "Save".
- Creating a hive with a colony needs a repository write that saves hive, colony and placement together.
- A placement created at the first scan starts today. A colony that lived in the hive before has to have its start date corrected in its placement history, or be placed with a date through "Put in colony".
- The scan inside a picker returns to the picker and does not open the colony or hive, unlike the scan button of the areas.
