# 0072 – The Queen Is a Record of Her Own

Date: 2026-11-12. Status: accepted (confirmed by the owner on 2026-11-18). Applies to milestone M28 ([queens and breeding](../02-features/queens-and-breeding.md)).

## Context
Today the colony carries `queenYear`, `queenMarked` and `queenNotes` ([data model](../03-domain/data-model.md#colony)). Breeding needs more: a mother, a father or drone source, a line, a mating, a stud-book number, results of tests and of the Körung, and the sale of queens. A queen lives in different colonies over time (requeening, moving a queen with her bees, a nucleus that grows into a colony), and her daughters carry her line on.

## Decision
- `Queen` is a synced record with its own fields (year, number, breed, line, mother, father, origin, mating, status). Pedigree is the chain of `motherQueenId`.
- `QueenAssignment` is a synced record with queen, colony, start and end. The colony's current queen is the assignment without an end. A queen moving to another colony closes one assignment and opens another; she does not get a new record. A new queen in a colony closes the old assignment, and the old queen gets a status such as replaced or dead.
- The colony fields `queenYear`, `queenMarked` and `queenNotes` are replaced. A migration creates a queen and an assignment for every colony that has them; a test runs the migration against the old schema version. The database migration and the upgrade of an older sync file derive the ids of the new queen and assignment from the colony and take their common fields from it, so two devices that convert the same colony create the same records and the sync merges them into one.
- The record sits in the beekeeping file, not in the business folder: queens belong to the bees. Only the sale of a queen (a business record) uses the business folder ([ADR 0032](0032-sync-format-2.md)). Breeding as a module is part of the premium business area ([ADR 0036](0036-business-area-is-premium.md)); recording a plain queen with year and marking stays free, like the fields it replaces ([ADR 0071](0071-premium-gate-as-a-port-open-as-a-preview.md): the bees stay free).

## Alternatives
- **More fields on the colony:** simple, but a queen that moves, a pedigree and a result per queen do not fit; the history is lost on every requeening. Rejected.
- **A separate pedigree table next to the colony fields:** two sources of truth for the same queen. Rejected.
- **A new queen record at every move:** breaks the pedigree and splits the test results of one queen. Rejected.

## Consequences
- The queen's colour, number and age follow her, not the colony.
- Inspections, tests and results refer to the colony and the date; the queen of that date follows from the assignments, so results can be attributed to the queen after a requeening.
- A change of the data model and the sync format with a migration; the colony list and the colony detail read the current queen.
