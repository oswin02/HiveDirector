package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ApiaryOverviewItemsTest {
    private val orchard = apiary("Obstwiese", locationText = "Hinter dem Hof")
    private val forest = apiary("Waldrand")
    private val meadow = apiary("Alm")
    private val v1 = hive("V-1", apiaryId = orchard.meta.id)
    private val v2 = hive("V-2", apiaryId = orchard.meta.id)
    private val v3 = hive("V-3", apiaryId = forest.meta.id)
    private val v4 = hive("V-4", apiaryId = orchard.meta.id)
    private val linde = colony("Linde").copy(inspectionIntervalDays = 7)
    private val akazie = colony("Akazie").copy(inspectionIntervalDays = 7)
    private val raps = colony("Raps").copy(inspectionIntervalDays = 7)
    private val dead = colony("Tot", status = ColonyStatus.DEAD)

    private fun build() = ApiaryOverviewItems.build(
        apiaries = listOf(orchard, forest, meadow),
        hives = listOf(v1, v2, v3, v4),
        colonies = listOf(linde, akazie, raps, dead),
        placements = listOf(
            placement(linde, v1, "2026-04-01"),
            placement(akazie, v2, "2026-04-01"),
            placement(raps, v3, "2026-04-01"),
            placement(dead, v4, "2026-04-01", "2026-09-01"),
        ),
        inspections = listOf(inspection(linde, "2026-10-01"), inspection(akazie, "2026-10-30"), inspection(raps, "2026-10-29")),
        treatments = listOf(treatment(akazie, "2026-10-25", withdrawalDays = 14), treatment(raps, "2026-09-01", withdrawalDays = 7)),
        seasons = SeasonIntervals.DEFAULT,
        today = TODAY,
    )

    @Test
    fun `LO-04 every apiary shows its active colonies, overdue inspections and running withdrawal periods`() {
        val byName = build().associateBy { it.name }

        assertEquals(ApiaryOverviewItem(orchard.meta.id, "Obstwiese", "Hinter dem Hof", activeColonies = 2, overdueInspections = 1, runningWithdrawals = 1), byName["Obstwiese"])
        assertEquals(ApiaryOverviewItem(forest.meta.id, "Waldrand", null, activeColonies = 1, overdueInspections = 0, runningWithdrawals = 0), byName["Waldrand"])
        assertEquals(ApiaryOverviewItem(meadow.meta.id, "Alm", null, activeColonies = 0, overdueInspections = 0, runningWithdrawals = 0), byName["Alm"])
    }

    @Test
    fun `LO-04 apiaries with overdue inspections come first, then by name`() {
        assertEquals(listOf("Obstwiese", "Alm", "Waldrand"), build().map { it.name })
    }

    @Test
    fun `AL-10 an apiary with coordinates offers a geo link with its name, one without offers none`() {
        val withPosition = orchard.copy(latitude = 46.7152, longitude = 11.6562)

        val items = ApiaryOverviewItems.build(listOf(withPosition, forest), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), SeasonIntervals.DEFAULT, TODAY)
            .associateBy { it.name }

        assertEquals("geo:46.7152,11.6562?q=46.7152,11.6562(Obstwiese)", items["Obstwiese"]?.navigateLink)
        assertNull(items["Waldrand"]?.navigateLink)
    }
}
