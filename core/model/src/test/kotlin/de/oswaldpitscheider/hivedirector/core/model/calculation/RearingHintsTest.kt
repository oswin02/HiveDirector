package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.StepColony
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// RS-10: what speaks against a starter or finisher.
class RearingHintsTest {

    /** Grafting on 20 May: the finisher is prepared on 11 May, the starter on 19 May, the cells move on 30 May. */
    private val graft = LocalDate.of(2027, 5, 20)
    private val starter = Colony(meta = testMeta(), name = "Anbrueter")
    private val finisher = Colony(meta = testMeta(), name = "Pflege")

    private fun treatment(colony: Colony, from: String, withdrawal: Int = 0, to: String? = null, deleted: Boolean = false) = Treatment(
        meta = testMeta().let { if (deleted) it.copy(deletedAt = it.updatedAt) else it }, colonyId = colony.meta.id, date = LocalDate.parse(from),
        endDate = to?.let(LocalDate::parse), product = "Oxal", withdrawalDays = withdrawal,
    )

    private fun hints(vararg treatments: Treatment, colonies: List<Colony> = listOf(starter, finisher), starterId: UUID? = starter.meta.id) =
        RearingHints.of(graft, RearingStep.table(), starterId, finisher.meta.id, colonies, treatments.toList())

    @Test
    fun `RS-10 no hint for active colonies without treatment in the days of the series`() {
        assertEquals(emptyList<RearingHint>(), hints(treatment(starter, "2027-05-18"), treatment(starter, "2027-05-31"), treatment(finisher, "2027-05-10")))
    }

    @Test
    fun `RS-10 a treatment on a day from the preparation of the colony to the moving of the cells`() {
        val first = treatment(starter, "2027-05-19")
        val last = treatment(finisher, "2027-05-30")

        assertEquals(
            listOf(RearingHint.Treated(StepColony.STARTER, starter.meta.id, listOf(first)), RearingHint.Treated(StepColony.FINISHER, finisher.meta.id, listOf(last))),
            hints(last, first),
        )
        // The days of a treatment over several days.
        val long = treatment(finisher, "2027-05-01", to = "2027-05-11")
        assertEquals(listOf(RearingHint.Treated(StepColony.FINISHER, finisher.meta.id, listOf(long))), hints(long))
    }

    @Test
    fun `RS-10 a withdrawal period that reaches into the days, on its end date it is over (RM-13)`() {
        val reaching = treatment(starter, "2027-05-01", withdrawal = 19)

        assertEquals(listOf(RearingHint.Treated(StepColony.STARTER, starter.meta.id, listOf(reaching))), hints(reaching))
        assertEquals(emptyList<RearingHint>(), hints(treatment(starter, "2027-05-01", withdrawal = 18)))
    }

    @Test
    fun `RS-10 a deleted treatment gives no hint`() {
        assertEquals(emptyList<RearingHint>(), hints(treatment(starter, "2027-05-20", deleted = true)))
    }

    @Test
    fun `RS-10 a colony that is not active or deleted, none for a colony that is not chosen`() {
        val dead = starter.copy(status = ColonyStatus.DEAD)

        assertEquals(listOf(RearingHint.NotActive(StepColony.STARTER, starter.meta.id)), hints(colonies = listOf(dead, finisher)))
        assertEquals(listOf(RearingHint.NotActive(StepColony.STARTER, starter.meta.id)), hints(colonies = listOf(finisher)))
        assertEquals(emptyList<RearingHint>(), hints(colonies = listOf(finisher), starterId = null))
    }

    @Test
    fun `RS-10 the days of the series count, also of a step that is switched off`() {
        val steps = RearingStep.table().map { if (it.step == RearingStep.STARTER_PREPARE) it.copy(day = -3, on = false) else it }
        val early = treatment(starter, "2027-05-17")

        val hints = RearingHints.of(graft, steps, starter.meta.id, null, listOf(starter), listOf(early))

        assertEquals(listOf(RearingHint.Treated(StepColony.STARTER, starter.meta.id, listOf(early))), hints)
    }
}
