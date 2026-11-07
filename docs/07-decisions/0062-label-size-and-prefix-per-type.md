# 0062 – Label Size and Prefix per Type

Date: 2026-11-07. Status: accepted. Adds HT-13, HT-14, HV-28, HV-29, QR-52 and QR-53.

## Context
All labels share one size from the settings (QR-11). A mating nuc is much smaller than a Dadant box, and a honey bucket smaller than a barrel, so one size does not fit every box. Labels printed in advance all start with `V-`, although the beekeeper numbers the boxes of each type apart. Containers have no type yet.

## Decision
- Every hive type, predefined or own, has an optional label size and a prefix for labels in advance (HT-13, HT-14). The predefined types have default prefixes; an own type is offered one from its name.
- New container types, a synced list like the own hive types, with a name, a prefix and an optional label size (HV-28). A container has an optional type (HV-29).
- A label takes the size of its type; without a type or a size, the size of the settings applies, as before.
- Labels of several sizes printed together get pages per size, each with its own grid (QR-52).
- In the forms for labels in advance, picking a type presets its prefix and size (QR-53).
- The sizes and prefixes are synced with their types, so all phones of an operation print alike. Database version 8 and sync format 7 add the fields and the container types.

## Alternatives
- **A size for every single hive or container:** most freedom, but every label would need its own size, and labels of one type would differ by accident.
- **One size for all containers:** simpler, but buckets and barrels need different labels.
- **Mixed sizes on one page:** saves paper, but the cuts no longer run through the page.
- **Device-local sizes:** like the label page of the settings, but every phone would have to be set up alike.

## Consequences
- The label page of the settings keeps margin, gap and the default size; a type changes only the size of its labels.
- A container created from a label printed in advance has no type; the beekeeper sets it afterwards.
- Deleting a container type is refused while a live container has it, as for own hive types (HT-06).
