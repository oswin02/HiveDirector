package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeBreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeKoerungRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePremiumAccess
import de.oswaldpitscheider.hivedirector.core.testing.inspectionWithTraits
import de.oswaldpitscheider.hivedirector.core.testing.koerungResult
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeVarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.assessment
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.needleTest
import de.oswaldpitscheider.hivedirector.core.testing.removal
import de.oswaldpitscheider.hivedirector.core.testing.sugarTest
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.testing.queenAssignment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// QN-02, QN-08, QN-11, QN-13: the page of a queen.
class QueenViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val queens = FakeQueenRepository()
    private val colonies = FakeColonyRepository()

    private val varroa = FakeVarroaTestRepository()
    private val removals = FakeHarvestRemovalRepository()
    private val assessmentRepo = FakeBreedingAssessmentRepository()
    private val koerungRepo = FakeKoerungRepository()
    private val attachmentRepo = FakeAttachmentRepository()
    private val inspectionRepo = FakeInspectionRepository()
    private val premium = FakePremiumAccess()

    private fun viewModel(id: UUID) = QueenViewModel(id, queens, colonies, varroa, removals, assessmentRepo, koerungRepo, attachmentRepo, inspectionRepo, premium, TEST_CLOCK, TEST_ZONE)

    private val QueenViewModel.page get() = state.value.page!!

    @Test
    fun `QN-02 QN-08 the page shows her colour and her pedigree, which ends at a mother from outside`() {
        val grandmother = queen(2021).copy(motherText = "Zucht Huber", line = "Troiseck")
        val mother = queen(2023, motherId = grandmother.meta.id)
        val q = queen(2025, motherId = mother.meta.id)
        queens.queens.value = listOf(grandmother, mother, q)

        val page = viewModel(q.meta.id).page

        assertEquals(QueenColour.BLUE, page.colour)
        assertEquals(listOf(2023, 2021), page.pedigree.map { it.year })
        assertEquals("Troiseck", page.pedigree.last().line)
        assertEquals("Zucht Huber", page.pedigreeEnd)
    }

    @Test
    fun `QN-11 the colonies she headed are listed newest first with their names and dates`() {
        val linde = colony("Linde")
        val bach = colony("Bach")
        val q = queen(2024)
        colonies.colonies.value = listOf(linde, bach)
        queens.queens.value = listOf(q)
        queens.assignments.value = listOf(queenAssignment(q, linde, "2024-05-01", "2025-06-01"), queenAssignment(q, bach, "2025-06-01"))

        val page = viewModel(q.meta.id).page

        assertEquals(listOf("Bach" to null, "Linde" to LocalDate.parse("2025-06-01")), page.colonies.map { it.colonyName to it.to })
        assertEquals(bach.meta.id, page.currentColonyId)
    }

    @Test
    fun `QN-13 ending her assignment because she died sets her status, the colony keeps no queen`() {
        val linde = colony("Linde")
        val q = queen(2024)
        colonies.colonies.value = listOf(linde)
        queens.queens.value = listOf(q)
        queens.assignments.value = listOf(queenAssignment(q, linde, "2024-05-01"))
        val viewModel = viewModel(q.meta.id)

        viewModel.requestEnd()
        assertEquals(TODAY to QueenStatus.DEAD, viewModel.state.value.ending!!.let { it.on to it.status })
        viewModel.updateEnd(viewModel.state.value.ending!!.copy(status = QueenStatus.DEAD))
        viewModel.confirmEnd()

        assertEquals(TODAY, queens.assignments.value.single().to)
        assertEquals(QueenStatus.DEAD, viewModel.page.status)
        assertNull(viewModel.state.value.ending)
        assertNull(viewModel.page.currentColonyId)
    }

    @Test
    fun `a deleted queen closes her page`() {
        assertTrue(viewModel(UUID.randomUUID()).state.value.closed)
    }

    @Test
    fun `BT-11 QN-14 the page lists the tests of the colonies she headed, only from the days she headed them`() {
        val linde = colony("Linde")
        val bach = colony("Bach")
        val old = queen(2023)
        val q = queen(2025)
        colonies.colonies.value = listOf(linde, bach)
        queens.queens.value = listOf(old, q)
        queens.assignments.value = listOf(
            queenAssignment(old, linde, "2023-05-01", "2026-06-01"),
            queenAssignment(q, linde, "2026-06-01"),
            queenAssignment(q, bach, "2025-06-01", "2026-05-01"),
        )
        varroa.needleTests.value = listOf(needleTest(linde, "2026-05-15"), needleTest(linde, "2026-06-10"), needleTest(bach, "2025-07-01"), needleTest(bach, "2026-07-01"))
        varroa.sugarTests.value = listOf(sugarTest(linde, "2026-07-03"))

        val rows = viewModel(q.meta.id).page.varroa

        assertEquals(listOf("2026-07-03", "2026-06-10", "2025-07-01").map(LocalDate::parse), rows.map { it.date })
        assertEquals(setOf(linde.meta.id, bach.meta.id), rows.map { it.colonyId }.toSet())
    }

    @Test
    fun `BT-12 the page shows the exclusion of the colony she heads, and none when she heads no colony`() {
        val linde = colony("Linde").copy(breedingExclusion = BreedingExclusion.STONEBROOD)
        val q = queen(2025)
        val free = queen(2024)
        colonies.colonies.value = listOf(linde)
        queens.queens.value = listOf(q, free)
        queens.assignments.value = listOf(queenAssignment(q, linde, "2026-06-01"))

        assertEquals(BreedingExclusion.STONEBROOD, viewModel(q.meta.id).page.exclusion)
        assertNull(viewModel(free.meta.id).page.exclusion)
    }

    @Test
    fun `BT-08 the page shows the yield of the colonies she headed, only in the years she headed them`() {
        val linde = colony("Linde")
        val bach = colony("Bach")
        val q = queen(2024)
        colonies.colonies.value = listOf(linde, bach)
        queens.queens.value = listOf(q)
        queens.assignments.value = listOf(queenAssignment(q, bach, "2024-05-01", "2025-06-01"), queenAssignment(q, linde, "2025-06-01"))
        removals.removals.value = listOf(
            removal(linde, "2024-06-01", 9), removal(linde, "2025-07-01", 12), removal(linde, "2026-06-01", 20),
            removal(bach, "2024-06-01", 10), removal(bach, "2025-07-01", 7), removal(bach, "2026-06-01", 8),
        )

        val rows = viewModel(q.meta.id).page.yields

        // Bach from 2024 to 2025, Linde from 2025 on; newest year first, within a year by colony name.
        assertEquals(listOf("Linde" to 2026, "Bach" to 2025, "Linde" to 2025, "Bach" to 2024), rows.map { it.colonyName to it.yield.year })
        assertEquals(20_000, rows.first().yield.grams)
    }

    @Test
    fun `BT-06 BT-07 the page shows the assessments of her colonies in the years she headed them, with the winter hardiness`() {
        val linde = colony("Linde")
        val bach = colony("Bach")
        val q = queen(2024)
        colonies.colonies.value = listOf(linde, bach)
        queens.queens.value = listOf(q)
        queens.assignments.value = listOf(queenAssignment(q, bach, "2024-05-01", "2025-06-01"), queenAssignment(q, linde, "2025-06-01"))
        assessmentRepo.assessments.value = listOf(
            assessment(bach, 2023, 8, 6), assessment(bach, 2024, 8, 4), assessment(linde, 2024, 9, 9), assessment(linde, 2025, 10, 5), assessment(bach, 2026, 9, 9),
        )

        val rows = viewModel(q.meta.id).page.assessments

        // Bach 2024 and 2025 (until June 2025), Linde 2025 and later; 2023 is before her time, and a year of a colony she left is not hers.
        assertEquals(listOf("Linde" to 2025, "Bach" to 2024), rows.map { it.colonyName to it.row.assessment.year })
        assertEquals(2, rows.first().row.hardiness?.score)
    }

    @Test
    fun `QN-09 the page lists the daughters of the queen, oldest first, and not queens of other mothers`() {
        val mother = queen(2023)
        val younger = queen(2026, motherId = mother.meta.id)
        val older = queen(2024, motherId = mother.meta.id).copy(line = "Troiseck")
        val stranger = queen(2025)
        queens.queens.value = listOf(mother, younger, older, stranger)

        val daughters = viewModel(mother.meta.id).page.daughters

        assertEquals(listOf(2024, 2026), daughters.map { it.year })
        assertEquals("Troiseck", daughters.first().line)
        assertTrue(viewModel(stranger.meta.id).page.daughters.isEmpty())
    }

    @Test
    fun `KO-06 KO-03 the page lists her results newest first, each within or outside the limits, and not those of other queens`() {
        val q = queen(2024)
        val other = queen(2025)
        queens.queens.value = listOf(q, other)
        koerungRepo.results.value = listOf(
            koerungResult(q, "2025-09-01"),
            koerungResult(q, "2026-09-10", mapOf(KoerungCount.HAIR_SHORT to 40, KoerungCount.HAIR_LONG to 10)),
            koerungResult(other, "2026-09-12"),
        )

        val rows = viewModel(q.meta.id).page.koerung

        assertEquals(listOf("2026-09-10", "2025-09-01"), rows.map { it.result.date.toString() })
        assertEquals(listOf(false, true), rows.map { it.withinLimits })
    }

    @Test
    fun `KO-06 the page shows the traits of the colonies she headed in the years she headed them, newest year first`() {
        val linde = colony("Linde")
        val bach = colony("Bach")
        val q = queen(2024)
        colonies.colonies.value = listOf(linde, bach)
        queens.queens.value = listOf(q)
        queens.assignments.value = listOf(queenAssignment(q, bach, "2024-05-01", "2025-06-01"), queenAssignment(q, linde, "2025-06-01"))
        inspectionRepo.inspections.value = listOf(
            inspectionWithTraits(bach, "2023-06-01", gentleness = 8),
            inspectionWithTraits(bach, "2024-06-01", gentleness = 6, calmness = 8),
            inspectionWithTraits(linde, "2025-07-01", gentleness = 7, swarmTendency = 6),
            inspectionWithTraits(linde, "2025-08-01", gentleness = 8),
            inspectionWithTraits(linde, "2026-07-01", calmness = 8),
        )

        val rows = viewModel(q.meta.id).page.traits

        // 2023 is before her time; Bach 2025 has no recording; Linde 2026 is this year (TEST_CLOCK).
        assertEquals(listOf("Linde" to 2026, "Linde" to 2025, "Bach" to 2024), rows.map { it.colonyName to it.traits.year })
        assertEquals(3.8, rows[1].traits.gentleness)
        assertEquals(3.0, rows[2].traits.gentleness)
    }

    @Test
    fun `QN-17 the page says whether the breeding functions are open, a closed gate keeps the results in view`() {
        val q = queen(2024)
        queens.queens.value = listOf(q)
        koerungRepo.results.value = listOf(koerungResult(q, "2026-09-10"))
        val viewModel = viewModel(q.meta.id)
        assertTrue(viewModel.page.breedingOpen)

        premium.open.value = false

        assertTrue(!viewModel.page.breedingOpen)
        assertEquals(1, viewModel.page.koerung.size)
    }

    @Test
    fun `KO-05 KO-06 each result of the page says how many papers it holds`() {
        val q = queen(2024)
        queens.queens.value = listOf(q)
        val first = koerungResult(q, "2025-09-01")
        val second = koerungResult(q, "2026-09-10")
        koerungRepo.results.value = listOf(first, second)
        attachmentRepo.attachments.value = listOf(
            paper(second, "a"), paper(second, "b"),
        )

        val rows = viewModel(q.meta.id).page.koerung

        assertEquals(listOf(second.meta.id to 2, first.meta.id to 0), rows.map { it.result.meta.id to it.papers })
    }

    private fun paper(result: de.oswaldpitscheider.hivedirector.core.model.KoerungResult, hashLetter: String) =
        de.oswaldpitscheider.hivedirector.core.model.Attachment(
            meta = de.oswaldpitscheider.hivedirector.core.testing.testMeta(), inspectionId = null, purchaseId = null,
            kind = de.oswaldpitscheider.hivedirector.core.model.AttachmentKind.KOERUNG_PAPER, hash = hashLetter.repeat(64),
            mimeType = de.oswaldpitscheider.hivedirector.core.model.Attachment.MIME_PDF, sizeBytes = 10, fileName = null, position = 0, koerungId = result.meta.id,
        )
}
