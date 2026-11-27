package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.util.UUID

/** LO-11, CA-05: what the daily notification sums up; [events] is the number of events that start that day. */
data class DueSummary(val inspections: Int, val apiaries: Int, val withdrawalEnds: Int, val tasks: Int, val outWinterings: Int = 0, val events: Int = 0) {
    companion object {
        /** [apiaryOf] maps a colony to the apiary of its hive; colonies without one count for no apiary. */
        fun of(items: List<DueItem>, apiaryOf: Map<UUID, UUID>, events: Int = 0): DueSummary {
            val inspections = items.filterIsInstance<DueItem.InspectionDue>()
            return DueSummary(
                inspections = inspections.size,
                apiaries = inspections.mapNotNull { apiaryOf[it.colony.meta.id] }.distinct().size,
                withdrawalEnds = items.count { it is DueItem.WithdrawalEnds },
                tasks = items.count { it is DueItem.TaskDue },
                outWinterings = items.count { it is DueItem.OutWinteringOpen },
                events = events,
            )
        }
    }
}
