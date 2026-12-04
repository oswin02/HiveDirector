package de.oswaldpitscheider.hivedirector.core.data.db

// SQL conditions for rows the app shows. A live record whose parent is deleted can only arrive
// through sync; it stays hidden and does not bring the parent back (SY-15, ADR 0010).

/** Live and its colony is live. For placements, inspections and treatments. */
const val VISIBLE_CHILD_OF_COLONY = "deletedAt IS NULL AND colonyId IN (SELECT id FROM colony WHERE deletedAt IS NULL)"

/** Live, and general or of a live colony. */
const val VISIBLE_TASK = "deletedAt IS NULL AND (colonyId IS NULL OR colonyId IN (SELECT id FROM colony WHERE deletedAt IS NULL))"

/** Live and its hive is live (WA-11). */
const val VISIBLE_STAY = "deletedAt IS NULL AND hiveId IN (SELECT id FROM hive WHERE deletedAt IS NULL)"

/** Live and its batch is live. */
const val VISIBLE_HARVEST_EXTRACTION = "deletedAt IS NULL AND batchId IN (SELECT id FROM harvest_batch WHERE deletedAt IS NULL)"

/** Live and its batch is live. */
const val VISIBLE_HARVEST_ENTRY = "deletedAt IS NULL AND batchId IN (SELECT id FROM harvest_batch WHERE deletedAt IS NULL)"

/** Live, and its inspection or its purchase is live (AT-09). An attachment of a live inspection of a deleted colony is hidden too. */
const val VISIBLE_ATTACHMENT = "deletedAt IS NULL AND (" +
    "inspectionId IN (SELECT id FROM inspection WHERE deletedAt IS NULL AND colonyId IN (SELECT id FROM colony WHERE deletedAt IS NULL)) OR " +
    "purchaseId IN (SELECT id FROM medicine_purchase WHERE deletedAt IS NULL) OR " +
    "bookingId IN (SELECT id FROM booking WHERE deletedAt IS NULL) OR " +
    "koerungId IN (SELECT id FROM koerung_result WHERE deletedAt IS NULL AND queenId IN (SELECT id FROM queen WHERE deletedAt IS NULL)) OR " +
    "analysisId IN (SELECT id FROM harvest_analysis WHERE deletedAt IS NULL AND batchId IN (SELECT id FROM harvest_batch WHERE deletedAt IS NULL)))"

/** CB-02: live, and its colony is live. */
const val VISIBLE_COMB_CHANGE = "deletedAt IS NULL AND colonyId IN (SELECT id FROM colony WHERE deletedAt IS NULL)"

/** FD-04: live, and its colony is live. */
const val VISIBLE_FEEDING = "deletedAt IS NULL AND colonyId IN (SELECT id FROM colony WHERE deletedAt IS NULL)"

/** CA-03: live, and the colony it names, if any, is live; an event of a deleted apiary stays. */
const val VISIBLE_CALENDAR_EVENT = "deletedAt IS NULL AND (colonyId IS NULL OR colonyId IN (SELECT id FROM colony WHERE deletedAt IS NULL))"

/** RS-08, RS-21: live, and its series is live. */
const val VISIBLE_REARING_CELL = "deletedAt IS NULL AND seriesId IN (SELECT id FROM rearing_series WHERE deletedAt IS NULL)"

/** CF-09: live, and its colony is live. */
const val VISIBLE_COLONY_FORMATION = "deletedAt IS NULL AND colonyId IN (SELECT id FROM colony WHERE deletedAt IS NULL)"

/** Live and its batch is live. */
const val VISIBLE_HARVEST_ANALYSIS = "deletedAt IS NULL AND batchId IN (SELECT id FROM harvest_batch WHERE deletedAt IS NULL)"

/** Live and its batch is live. */
const val VISIBLE_HARVEST_FILLING = "deletedAt IS NULL AND batchId IN (SELECT id FROM harvest_batch WHERE deletedAt IS NULL)"

/** Live and its batch is live. */
const val VISIBLE_HARVEST_LIQUEFACTION = "deletedAt IS NULL AND batchId IN (SELECT id FROM harvest_batch WHERE deletedAt IS NULL)"

/** Live and its item is live (ST-12). */
const val VISIBLE_STOCK_BOOKING = "deletedAt IS NULL AND itemId IN (SELECT id FROM stock_item WHERE deletedAt IS NULL)"

/** Live and its sale is live (SA-13). */
const val VISIBLE_SALE_LINE = "deletedAt IS NULL AND saleId IN (SELECT id FROM sale WHERE deletedAt IS NULL)"
