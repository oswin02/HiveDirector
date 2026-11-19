package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.util.UUID

/** LO-11: what the daily notification sums up. */
data class DueSummary(val inspections: Int, val apiaries: Int, val withdrawalEnds: Int, val tasks: Int, val outWinterings: Int = 0) {
    companion object {
        /** [apiaryOf] maps a colony to the apiary of its hive; colonies without one count for no apiary. */
        fun of(items: List<DueItem>, apiaryOf: Map<UUID, UUID>): DueSummary {
            val inspections = items.filterIsInstance<DueItem.InspectionDue>()
            return DueSummary(
                inspections = inspections.size,
                apiaries = inspections.mapNotNull { apiaryOf[it.colony.meta.id] }.distinct().size,
                withdrawalEnds = items.count { it is DueItem.WithdrawalEnds },
                tasks = items.count { it is DueItem.TaskDue },
                outWinterings = items.count { it is DueItem.OutWinteringOpen },
            )
        }
    }
}
