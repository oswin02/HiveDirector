package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueDateCalculator
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoLink
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.calculation.RecordsByColony
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import java.time.LocalDate
import java.util.UUID

/** One apiary in the overview (LO-04). */
data class ApiaryOverviewItem(
    val id: UUID,
    val name: String,
    val locationText: String?,
    val activeColonies: Int,
    val overdueInspections: Int,
    val runningWithdrawals: Int,
    /** AL-10: the geo link for "Navigate"; null for an apiary without coordinates. */
    val navigateLink: String? = null,
    /** AC-08: for the filter by contact; the card does not show the contact. */
    val contactId: UUID? = null,
)

/** The apiary overview: what each apiary needs, those with overdue inspections first (LO-04). */
internal object ApiaryOverviewItems {
    fun build(
        apiaries: List<Apiary>,
        hives: List<Hive>,
        colonies: List<Colony>,
        placements: List<ColonyPlacement>,
        inspections: List<Inspection>,
        treatments: List<Treatment>,
        seasons: SeasonIntervals,
        today: LocalDate,
    ): List<ApiaryOverviewItem> {
        val records = RecordsByColony(inspections, placements, treatments)
        val apiaryOfHive = hives.associate { it.meta.id to it.apiaryId }
        // The active colonies of each apiary, through the hive of their open placement.
        val coloniesByApiary = colonies.filter { it.status == ColonyStatus.ACTIVE && !it.meta.isDeleted }.groupBy { colony ->
            Placements.currentHive(colony.meta.id, records.placements(colony.meta.id))?.let(apiaryOfHive::get)
        }
        return apiaries.map { apiary ->
            val active = coloniesByApiary[apiary.meta.id].orEmpty()
            ApiaryOverviewItem(
                id = apiary.meta.id,
                name = apiary.name,
                locationText = apiary.locationText,
                activeColonies = active.size,
                overdueInspections = active.count { colony ->
                    val id = colony.meta.id
                    DueDateCalculator.nextInspectionDue(colony, records.inspections(id), records.placements(id), seasons, today)?.isBefore(today) == true
                },
                runningWithdrawals = active.count { DueDateCalculator.withdrawalActiveUntil(records.treatments(it.meta.id), today) != null },
                navigateLink = apiary.navigateLink(),
                contactId = apiary.contactId,
            )
        }.sortedWith(compareByDescending<ApiaryOverviewItem> { it.overdueInspections > 0 }.thenBy(NaturalOrder) { it.name })
    }
}

/** AL-10: the geo link of an apiary with coordinates, named like the apiary. */
internal fun Apiary.navigateLink(): String? {
    val latitude = latitude ?: return null
    val longitude = longitude ?: return null
    return GeoLink.of(latitude, longitude, name)
}
