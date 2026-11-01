package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyGlance
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** LF-04: how long ago the latest inspection was, in the unit the card shows. */
data class InspectionAge(val unit: Unit, val count: Int) {
    enum class Unit { NONE, TODAY, YESTERDAY, DAYS, WEEKS, MONTHS }

    companion object {
        private const val LAST_DAYS = 13
        private const val LAST_WEEKS = 59

        fun of(latest: LocalDate?, today: LocalDate): InspectionAge {
            if (latest == null) return InspectionAge(Unit.NONE, 0)
            val days = ChronoUnit.DAYS.between(latest, today).toInt()
            return when {
                days <= 0 -> InspectionAge(Unit.TODAY, 0)
                days == 1 -> InspectionAge(Unit.YESTERDAY, 1)
                days <= LAST_DAYS -> InspectionAge(Unit.DAYS, days)
                days <= LAST_WEEKS -> InspectionAge(Unit.WEEKS, days / 7)
                else -> InspectionAge(Unit.MONTHS, days / 30)
            }
        }
    }
}

/** LF-05: what matters now for a colony, in the order the card shows it. */
sealed interface ColonyNote {
    data class Withdrawal(val until: LocalDate) : ColonyNote

    data object InspectionOverdue : ColonyNote

    /** Due today ([inDays] 0) or within the next 6 days. */
    data class InspectionSoon(val inDays: Int) : ColonyNote

    companion object {
        private const val SOON_DAYS = 6

        fun of(glance: ColonyGlance, status: ColonyStatus, today: LocalDate): List<ColonyNote> = buildList {
            glance.withdrawalUntil?.let { add(Withdrawal(it)) }
            val next = glance.nextInspection?.takeIf { status == ColonyStatus.ACTIVE } ?: return@buildList
            val days = ChronoUnit.DAYS.between(today, next).toInt()
            when {
                days < 0 -> add(InspectionOverdue)
                days <= SOON_DAYS -> add(InspectionSoon(days))
            }
        }
    }
}
