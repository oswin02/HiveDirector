package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import java.util.UUID

/** TT-05: the minutes of some entries, in total and per activity, apiary and person, the biggest first. */
data class TimeTotals(
    val minutes: Int,
    val byActivity: Map<ActivityType, Int>,
    /** The key null holds the entries without an apiary, also the ones of a colony. */
    val byApiary: Map<UUID?, Int>,
    val byPerson: Map<UUID, Int>,
) {
    companion object {
        fun of(entries: List<TimeEntry>): TimeTotals = TimeTotals(
            minutes = entries.sumOf { it.durationMinutes },
            byActivity = sum(entries) { it.activity },
            byApiary = sum(entries) { it.apiaryId },
            byPerson = sum(entries) { it.personId },
        )

        private fun <K> sum(entries: List<TimeEntry>, key: (TimeEntry) -> K): Map<K, Int> {
            val sums = LinkedHashMap<K, Int>()
            entries.forEach { sums[key(it)] = (sums[key(it)] ?: 0) + it.durationMinutes }
            return sums.entries.sortedByDescending { it.value }.associate { it.key to it.value }
        }
    }
}
