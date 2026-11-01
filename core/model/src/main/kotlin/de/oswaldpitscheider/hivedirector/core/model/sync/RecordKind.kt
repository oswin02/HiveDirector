package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.Treatment

/** The record types of the sync file, in the order of their arrays. */
enum class RecordKind(val arrayName: String) {
    APIARY("apiaries"),
    HIVE("hives"),
    COLONY("colonies"),
    COLONY_PLACEMENT("colonyPlacements"),
    INSPECTION("inspections"),
    TREATMENT("treatments"),
    HARVEST_BATCH("harvestBatches"),
    HARVEST_ENTRY("harvestEntries"),
    REMINDER("reminders"),
    ;

    companion object {
        fun of(record: SyncedRecord): RecordKind = when (record) {
            is Apiary -> APIARY
            is Hive -> HIVE
            is Colony -> COLONY
            is ColonyPlacement -> COLONY_PLACEMENT
            is Inspection -> INSPECTION
            is Treatment -> TREATMENT
            is HarvestBatch -> HARVEST_BATCH
            is HarvestEntry -> HARVEST_ENTRY
            is Reminder -> REMINDER
        }
    }
}
