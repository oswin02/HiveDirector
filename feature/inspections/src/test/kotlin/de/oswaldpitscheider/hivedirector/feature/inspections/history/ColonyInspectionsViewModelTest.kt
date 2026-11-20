package de.oswaldpitscheider.hivedirector.feature.inspections.history

import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.stay
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import de.oswaldpitscheider.hivedirector.core.testing.placement
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import java.time.LocalDate

class ColonyInspectionsViewModelTest {

    private val photos = FakeAttachmentRepository()

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val inspections = FakeInspectionRepository()
    private val colonies = FakeColonyRepository()
    private val settings = FakeSettingsRepository()
    private val persons = FakePersonRepository()
    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }

    // Today (31 October) the season default is 14 days.
    private val linde = colony("Linde").also { colonies.colonies.value = listOf(it) }

    private fun sectionOf() =
        ColonyInspectionsViewModel(linde.meta.id, inspections, colonies, persons, hives, apiaries, settings, photos, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `HM-41 the detail shows the latest three inspections and says when there are more`() {
        val dates = listOf("2026-10-01", "2026-10-08", "2026-10-15", "2026-10-22")
        inspections.inspections.value = dates.map { inspection(linde, date = it) }

        val state = sectionOf().state.value

        assertEquals(listOf("2026-10-22", "2026-10-15", "2026-10-08"), state.rows.map { it.date.toString() })
        assertTrue(state.more)

        inspections.inspections.value = dates.take(3).map { inspection(linde, date = it) }
        assertFalse(sectionOf().state.value.more)
    }

    @Test
    fun `IN-10 the history lists inspections newest first with date and key values`() {
        val older = inspection(linde, date = "2026-10-01", strength = 2)
        val newer = inspection(linde, date = "2026-10-20").copy(
            broodFrames = 6,
            queenSeen = true,
            queenCells = QueenCells.SWARM,
        )
        val other = inspection(colony("Akazie"), date = "2026-10-25")
        inspections.inspections.value = listOf(older, other, newer)

        val rows = sectionOf().state.value.rows

        assertEquals(listOf(newer.meta.id, older.meta.id), rows.map { it.id })
        assertEquals(
            InspectionRow(newer.meta.id, LocalDate.parse("2026-10-20"), null, null, 6, true, QueenCells.SWARM, null),
            rows.first(),
        )
        assertEquals(2, rows.last().strength)
    }

    @Test
    fun `WA-14 each inspection shows the apiary where the colony's hive stood that day`() {
        val forest = apiary("Waldrand")
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(forest, orchard)
        val v1 = hive("V-1")
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01"))
        hives.stays.value = listOf(stay(v1, forest, from = "2026-04-01", to = "2026-07-10"), stay(v1, orchard, from = "2026-07-10"))
        inspections.inspections.value = listOf(inspection(linde, "2026-06-01"), inspection(linde, "2026-08-01"), inspection(linde, "2026-03-01"))

        assertEquals(listOf("Obstwiese", "Waldrand", null), sectionOf().state.value.rows.map { it.apiaryName })
    }

    @Test
    fun `IN-12 the next due date is recalculated after saving, editing and deleting an inspection`() = runTest {
        colonies.placements.value = listOf(placement(linde, hive("V-1"), from = "2026-09-01"))
        val section = sectionOf()
        // RM-02: without inspections, the first placement plus 14 days.
        assertEquals(LocalDate.parse("2026-09-15"), section.state.value.nextDue)

        val saved = inspections.create(InspectionInput(linde.meta.id, LocalDate.parse("2026-10-25")))
        assertEquals(LocalDate.parse("2026-11-08"), section.state.value.nextDue)

        val id = (saved as WriteResult.Saved).value.meta.id
        inspections.update(id, InspectionInput(linde.meta.id, LocalDate.parse("2026-10-10")))
        assertEquals(LocalDate.parse("2026-10-24"), section.state.value.nextDue)

        inspections.delete(id)
        assertEquals(LocalDate.parse("2026-09-15"), section.state.value.nextDue)
    }

    @Test
    fun `IN-12 the next due date follows the colony's own interval`() {
        inspections.inspections.value = listOf(inspection(linde, date = "2026-10-25"))
        val section = sectionOf()

        colonies.colonies.value = listOf(linde.copy(inspectionIntervalDays = 3))

        assertEquals(LocalDate.parse("2026-10-28"), section.state.value.nextDue)
    }

    @Test
    fun `a due date before today is shown as overdue`() {
        inspections.inspections.value = listOf(inspection(linde, date = "2026-10-01"))

        val state = sectionOf().state.value

        assertEquals(LocalDate.parse("2026-10-15"), state.nextDue)
        assertTrue(state.overdue)
    }

    @Test
    fun `RM-04 a colony that is not active has no next due date`() {
        colonies.colonies.value = listOf(linde.copy(status = ColonyStatus.SOLD))
        inspections.inspections.value = listOf(inspection(linde, date = "2026-10-25"))

        val state = sectionOf().state.value

        assertFalse(state.loading)
        assertNull(state.nextDue)
        assertFalse(state.overdue)
    }

    @Test
    fun `WA-02 the history shows who inspected next to the date`() {
        val hans = person("Hans")
        persons.persons.value = listOf(hans)
        inspections.inspections.value = listOf(
            inspection(linde, date = "2026-10-20").copy(personId = hans.meta.id),
            inspection(linde, date = "2026-10-01"),
        )

        assertEquals(listOf("Hans", null), sectionOf().state.value.rows.map { it.personName })
    }

    @Test
    fun `PH-05 an inspection with photos shows how many it has, one without shows none`() {
        val withPhotos = inspection(linde, "2026-06-01").also { inspections.inspections.value = listOf(it, inspection(linde, "2026-05-01")) }
        kotlinx.coroutines.runBlocking {
            repeat(2) { n ->
                photos.add(AttachmentInput(inspectionId = withPhotos.meta.id, kind = AttachmentKind.PHOTO, hash = "%064x".format(n), mimeType = Attachment.MIME_JPEG, sizeBytes = 1))
            }
        }

        val rows = sectionOf().state.value.rows

        assertEquals(listOf(2, 0), rows.map { it.photoCount })
    }

    @Test
    fun `BT-04 BT-05 the detail summarizes the traits of the year with their recordings`() {
        fun traits(date: String, gentle: Int?, calm: Int?, swarm: Int?) = inspection(linde, date = date).copy(
            gentleness = gentle?.let(::TraitScore), calmness = calm?.let(::TraitScore), swarmTendency = swarm?.let(::TraitScore),
        )
        inspections.inspections.value = listOf(traits("2026-05-01", 8, 7, 8), traits("2026-06-01", 6, 6, 5), inspection(linde, date = "2026-07-01"))

        val summary = sectionOf().state.value.traits!!

        assertEquals(listOf(2026, 3.5, 3.3, 2), listOf(summary.year, summary.gentleness, summary.calmness, summary.recordings))
        assertEquals(TraitScore(5), summary.swarmTendency)
        assertTrue(summary.belowGuide)
    }

    @Test
    fun `BT-04 a colony without any trait shows no summary`() {
        inspections.inspections.value = listOf(inspection(linde, date = "2026-07-01"))

        assertNull(sectionOf().state.value.traits)
    }

    @Test
    fun `IN-15 a row of the history has the combs given and taken`() {
        val changes = CombChanges(foundation = 2, broodCombs = -1)
        inspections.inspections.value = listOf(inspection(linde, date = "2026-10-20").copy(combChanges = changes))

        assertEquals(changes, sectionOf().state.value.rows.single().combChanges)
    }
}
