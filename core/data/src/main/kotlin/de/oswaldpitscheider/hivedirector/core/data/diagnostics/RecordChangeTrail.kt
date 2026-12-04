package de.oswaldpitscheider.hivedirector.core.data.diagnostics

import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ER-08: which kinds of records were changed, taken from the database's change tracking, so every write of every
 * screen and of the sync is covered without each one reporting it. Only table names, never content.
 */
class RecordChangeTrail @Inject constructor(private val db: HiveDirectorDatabase, private val log: ErrorLog) {

    /** Call once, from the application. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            db.invalidationTracker.createFlow(*TABLES, emitInitialState = false).collect { tables ->
                log.step(Steps.changed(tables))
            }
        }
    }

    companion object {
        val TABLES = arrayOf("apiary", "hive", "colony", "colony_placement", "inspection", "treatment", "harvest_batch", "harvest_entry", "task", "person", "hive_stay", "own_hive_type", "template", "hive_type_setting", "harvest_removal", "harvest_extraction", "harvest_container", "container_type", "attachment", "medicine_purchase", "vehicle", "time_entry", "trip", "harvest_analysis", "harvest_filling", "harvest_liquefaction", "harvest_cleaning", "contact", "stock_item", "stock_booking", "booking", "booking_subcategory", "product", "customer", "sale", "sale_line", "honey_correction", "queen", "queen_assignment", "needle_test", "sugar_test", "breeding_assessment", "koerung_result", "colony_formation", "comb_change", "feeding", "calendar_event", "mating_station", "rearing_series", "rearing_cell")
    }
}
