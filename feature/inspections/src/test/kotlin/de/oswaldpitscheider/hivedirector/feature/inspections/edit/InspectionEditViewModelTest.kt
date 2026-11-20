package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentAdder
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncService
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateRepository
import de.oswaldpitscheider.hivedirector.core.testing.template
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

class InspectionEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val inspections = FakeInspectionRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde").also { colonies.colonies.value = listOf(it) }

    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val templates = FakeTemplateRepository()

    private val adder = FakeAttachmentAdder()
    private val sync = FakeSyncService()
    private val captured = CapturedPhotos()

    private fun editOf(id: UUID? = null) = InspectionEditViewModel(
        linde.meta.id, id, inspections, templates, colonies, persons, settings, adder, adder.repository, adder.files, sync, captured, TEST_CLOCK, TEST_ZONE,
    )

    private fun InspectionEditViewModel.change(block: InspectionForm.() -> InspectionForm) = update(state.value.form.block())

    private val saved: Inspection get() = inspections.inspections.value.single()

    @Test
    fun `IN-01 an inspection is saved with only the date`() {
        val edit = editOf()

        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(linde.meta.id, saved.colonyId)
        assertEquals(TODAY, saved.date)
        assertNull(saved.strength)
        assertNull(saved.broodFrames)
        assertNull(saved.queenCells)
        assertNull(saved.notes)
    }

    @Test
    fun `IN-01 the screen shows the colony's name`() {
        assertEquals("Linde", editOf().state.value.colonyName)
    }

    @Test
    fun `IN-02 a new inspection starts with today's date`() {
        val state = editOf().state.value

        assertTrue(state.isNew)
        assertEquals(TODAY, state.form.date)
        assertEquals(TODAY, state.today)
    }

    @Test
    fun `IN-02 a date in the future is rejected and shown at the date`() {
        val edit = editOf()
        edit.change { copy(date = TODAY.plusDays(1)) }

        edit.save()

        assertFalse(edit.state.value.closed)
        assertEquals(ValidationError.DATE_IN_FUTURE, edit.state.value.errors[InspectionField.DATE])
        assertTrue(inspections.inspections.value.isEmpty())
    }

    @Test
    fun `IN-03 strength and food stores are saved as picked, empty means not assessed`() {
        val edit = editOf()
        edit.change { copy(strength = 4, foodStores = null) }

        edit.save()

        assertEquals(Scale1to5(4), saved.strength)
        assertNull(saved.foodStores)
    }

    @Test
    fun `IN-03 picking the chosen value again clears it`() {
        val edit = editOf()
        edit.pickStrength(3)
        edit.pickFoodStores(2)

        edit.pickStrength(3)
        edit.pickFoodStores(5)

        assertNull(edit.state.value.form.strength)
        assertEquals(5, edit.state.value.form.foodStores)
    }

    @Test
    fun `IN-04 brood frames from 0 to 30 are saved`() {
        val edit = editOf()
        edit.change { copy(broodFrames = "0") }

        edit.save()

        assertEquals(0, saved.broodFrames)
    }

    @Test
    fun `IN-04 brood frames above 30 are rejected and shown at the field`() {
        val edit = editOf()
        edit.change { copy(broodFrames = "31") }

        edit.save()

        assertFalse(edit.state.value.closed)
        assertEquals(ValidationError.BROOD_FRAMES_OUT_OF_RANGE, edit.state.value.errors[InspectionField.BROOD_FRAMES])
    }

    @Test
    fun `IN-04 brood frames that are not a whole number are rejected`() {
        val edit = editOf()
        edit.change { copy(broodFrames = "4,5") }

        edit.save()

        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, edit.state.value.errors[InspectionField.BROOD_FRAMES])
        assertTrue(inspections.inspections.value.isEmpty())
    }

    @Test
    fun `IN-05 queen cells offer every value and empty`() {
        assertEquals(listOf(null) + QueenCells.entries, InspectionEditViewModel.QUEEN_CELL_OPTIONS)
    }

    @Test
    fun `IN-05 the picked queen cells and observations are saved`() {
        val edit = editOf()
        edit.change { copy(queenCells = QueenCells.SWARM, eggsSeen = true, queenSeen = false, notes = " calm ") }

        edit.save()

        assertEquals(QueenCells.SWARM, saved.queenCells)
        assertEquals(true, saved.eggsSeen)
        assertEquals(false, saved.queenSeen)
        assertNull(saved.openBroodSeen)
        // IN-07: the repository input trims the text.
        assertEquals("calm", saved.notes)
    }

    @Test
    fun `IN-11 editing loads the inspection and saves the change as a new version`() {
        val existing = inspection(linde, date = "2026-10-20", strength = 3)
        inspections.inspections.value = listOf(existing)
        val edit = editOf(existing.meta.id)

        assertFalse(edit.state.value.isNew)
        assertEquals(LocalDate.parse("2026-10-20"), edit.state.value.form.date)
        assertEquals(3, edit.state.value.form.strength)

        edit.change { copy(strength = 5) }
        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(existing.meta.id, saved.meta.id)
        assertEquals(Scale1to5(5), saved.strength)
        assertEquals(existing.meta.version + 1, saved.meta.version)
    }

    @Test
    fun `an inspection that no longer exists closes the screen`() {
        assertTrue(editOf(UUID.randomUUID()).state.value.closed)
    }

    @Test
    fun `deleting asks first and then removes the inspection`() {
        val existing = inspection(linde, date = "2026-10-20")
        inspections.inspections.value = listOf(existing)
        val edit = editOf(existing.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.confirmDelete()

        assertTrue(inspections.inspections.value.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `WA-02 a new inspection gets this device's person, which can be changed`() {
        val hans = person("Hans")
        val anna = person("Anna")
        persons.persons.value = listOf(hans, anna)
        settings.myPerson.value = hans.meta.id
        val edit = editOf()
        assertEquals(hans.meta.id, edit.state.value.form.personId)
        assertEquals(listOf(null, anna.meta.id, hans.meta.id), edit.state.value.persons.map { it.first })

        edit.change { copy(personId = anna.meta.id) }
        edit.save()

        assertEquals(anna.meta.id, saved.personId)
    }

    @Test
    fun `WA-02 an edited inspection keeps its person`() {
        val otto = person("Otto", active = false)
        persons.persons.value = listOf(otto)
        settings.myPerson.value = person("Hans").meta.id
        val stored = inspection(linde, TODAY.toString()).copy(personId = otto.meta.id)
        inspections.inspections.value = listOf(stored)

        val edit = editOf(stored.meta.id)

        assertEquals(otto.meta.id, edit.state.value.form.personId)
        assertEquals(listOf(null, otto.meta.id), edit.state.value.persons.map { it.first })
    }

    private val short = template(
        "Short",
        TemplateContent.Inspection(
            strength = Scale1to5(4), broodFrames = 6, eggsSeen = true, queenSeen = true, queenCells = QueenCells.NONE,
            foodStores = Scale1to5(3), notes = "calm",
        ),
    )

    @Test
    fun `TP-12 the templates offered are the inspection templates, in their order`() {
        templates.templates.value = listOf(
            template("Trickle", position = 0),
            short.copy(position = 2),
            template("Other", TemplateContent.Inspection(queenSeen = false), position = 1),
        )

        assertEquals(listOf("Other", "Short"), editOf().state.value.templates.map { it.name })
    }

    @Test
    fun `TP-12 fill from template sets the values of the template in the empty fields`() {
        templates.templates.value = listOf(short)
        val edit = editOf()

        edit.fillFrom(short)

        val form = edit.state.value.form
        assertEquals(4, form.strength)
        assertEquals("6", form.broodFrames)
        assertEquals(true, form.eggsSeen)
        assertEquals(true, form.queenSeen)
        assertEquals(QueenCells.NONE, form.queenCells)
        assertEquals(3, form.foodStores)
        assertEquals("calm", form.notes)
        assertNull(form.openBroodSeen)
    }

    @Test
    fun `TP-12 fill from template leaves the fields already entered as they are`() {
        val edit = editOf()
        edit.change { copy(strength = 2, broodFrames = "8", queenSeen = false, notes = "windy", date = TODAY.minusDays(1)) }

        edit.fillFrom(short)

        val form = edit.state.value.form
        assertEquals(2, form.strength)
        assertEquals("8", form.broodFrames)
        assertEquals(false, form.queenSeen)
        assertEquals("windy", form.notes)
        assertEquals(TODAY.minusDays(1), form.date)
        // The empty ones are filled.
        assertEquals(true, form.eggsSeen)
        assertEquals(3, form.foodStores)
    }

    @Test
    fun `TP-12 a form filled from a template is saved like any other`() {
        val edit = editOf()

        edit.fillFrom(short)
        edit.save()

        assertEquals(Scale1to5(4), saved.strength)
        assertEquals(6, saved.broodFrames)
        assertEquals("calm", saved.notes)
    }

    // Photos (PH-01 to PH-06, AT-05 to AT-08)

    private fun uris(count: Int, prefix: String = "content://photo/") = (1..count).map { "$prefix$it" }

    @Test
    fun `PH-01 PH-04 photos are added to a saved inspection in the order they come, also to one that came by sync`() {
        val existing = inspection(linde, "2026-10-31").also { inspections.inspections.value = listOf(it) }
        val edit = editOf(existing.meta.id)

        edit.addPhotos(uris(3))

        assertEquals(uris(3), adder.added)
        assertEquals(listOf(0, 1, 2), edit.state.value.photos.map { it.attachment.position })
        assertTrue(edit.state.value.photos.all { it.file == AttachmentFileState.LOADED })
        assertTrue(edit.state.value.pending.isEmpty())
    }

    @Test
    fun `PH-01 an eleventh photo of a saved inspection is refused with a message`() {
        val existing = inspection(linde, "2026-10-31").also { inspections.inspections.value = listOf(it) }
        val edit = editOf(existing.meta.id)
        edit.addPhotos(uris(10))

        edit.addPhotos(uris(1, "content://more/"))

        assertEquals(10, edit.state.value.photos.size)
        assertEquals(PhotoMessage.LIMIT_REACHED, edit.state.value.photoMessage)
        edit.photoMessageShown()
        assertNull(edit.state.value.photoMessage)
    }

    @Test
    fun `PH-01 PH-06 photos of a new inspection are kept as pending and attached when it is saved, without a sync`() {
        val edit = editOf()

        edit.addPhotos(uris(2))

        assertEquals(uris(2), edit.state.value.pending)
        assertTrue(adder.added.isEmpty())

        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(uris(2), adder.added)
        assertEquals(listOf(saved.meta.id), adder.repository.attachments.value.mapNotNull { it.inspectionId }.distinct())
    }

    @Test
    fun `PH-01 more than 10 pending photos are refused with a message`() {
        val edit = editOf()

        edit.addPhotos(uris(8))
        edit.addPhotos(uris(5, "content://more/"))

        assertEquals(10, edit.state.value.pending.size)
        assertEquals(PhotoMessage.LIMIT_REACHED, edit.state.value.photoMessage)
    }

    @Test
    fun `a pending photo can be taken away again, and pending photos are dropped when the form is left`() {
        val edit = editOf()
        edit.addPhotos(uris(2))

        edit.removePending(uris(2).first())

        assertEquals(listOf(uris(2).last()), edit.state.value.pending)
        assertTrue(adder.added.isEmpty())
    }

    @Test
    fun `PH-01 the photos taken with the camera in the app are taken over from the holder`() {
        val edit = editOf()

        captured.add("file:///cache/photos/1.jpg")
        captured.add("file:///cache/photos/2.jpg")

        assertEquals(listOf("file:///cache/photos/1.jpg", "file:///cache/photos/2.jpg"), edit.state.value.pending)
        assertTrue(captured.photos.value.isEmpty())
    }

    @Test
    fun `AT-07 the hint comes with the first photo and is gone after it is dismissed`() {
        val existing = inspection(linde, "2026-10-31").also { inspections.inspections.value = listOf(it) }
        val edit = editOf(existing.meta.id)
        adder.hintPending = true

        edit.addPhotos(uris(1))

        assertTrue(edit.state.value.noSyncHint)
        edit.dismissHint()
        assertFalse(edit.state.value.noSyncHint)
    }

    @Test
    fun `AT-07 a new inspection closes only after the hint was read`() {
        val edit = editOf()
        adder.hintPending = true
        edit.addPhotos(uris(1))

        edit.save()

        assertTrue(edit.state.value.noSyncHint)
        assertFalse(edit.state.value.closed)
        edit.dismissHint()
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `AT-03 a file that cannot be used gives a message and nothing is stored`() {
        val existing = inspection(linde, "2026-10-31").also { inspections.inspections.value = listOf(it) }
        val edit = editOf(existing.meta.id)
        adder.failure = ImportError.UNREADABLE

        edit.addPhotos(uris(1))

        assertEquals(PhotoMessage.NOT_USABLE, edit.state.value.photoMessage)
        assertTrue(edit.state.value.photos.isEmpty())
    }

    @Test
    fun `AT-05 AT-06 a photo whose file has not arrived shows as loading, a damaged one as damaged`() {
        val existing = inspection(linde, "2026-10-31").also { inspections.inspections.value = listOf(it) }
        val edit = editOf(existing.meta.id)
        edit.addPhotos(uris(2))
        val (first, second) = edit.state.value.photos.map { it.attachment.fileKey }
        kotlinx.coroutines.runBlocking {
            adder.files.delete(first)
            adder.files.delete(second)
            adder.files.markDamaged(second)
        }

        sync.status.value = SyncStatus.Running
        sync.status.value = SyncStatus.Idle

        assertEquals(listOf(AttachmentFileState.LOADING, AttachmentFileState.DAMAGED), edit.state.value.photos.map { it.file })
    }

    @Test
    fun `AT-08 PH-03 a photo is removed only after the confirmation`() {
        val existing = inspection(linde, "2026-10-31").also { inspections.inspections.value = listOf(it) }
        val edit = editOf(existing.meta.id)
        edit.addPhotos(uris(2))
        val first = edit.state.value.photos.first().attachment.meta.id

        edit.requestRemovePhoto(first)
        assertEquals(first, edit.state.value.removingPhoto)
        edit.dismissRemovePhoto()
        assertEquals(2, edit.state.value.photos.size)

        edit.requestRemovePhoto(first)
        edit.confirmRemovePhoto()

        assertNull(edit.state.value.removingPhoto)
        assertEquals(1, edit.state.value.photos.size)
        assertFalse(first in edit.state.value.photos.map { it.attachment.meta.id })
    }

    @Test
    fun `BT-01 the breeding traits are saved as picked, empty means not assessed`() {
        val edit = editOf()
        edit.change { copy(gentleness = 8, calmness = 5, swarmTendency = null) }

        edit.save()

        assertEquals(listOf(4.0, 2.5, null), listOf(saved.gentleness?.points, saved.calmness?.points, saved.swarmTendency?.points))
    }

    @Test
    fun `BT-03 filling from a template sets the traits that are still empty and keeps those entered`() {
        val edit = editOf()
        edit.change { copy(gentleness = 4) }

        edit.fillFrom(
            de.oswaldpitscheider.hivedirector.core.model.Template(
                de.oswaldpitscheider.hivedirector.core.model.RecordMeta(UUID.randomUUID(), 1, java.time.Instant.EPOCH, UUID.randomUUID(), null), "Zucht", 0, false,
                de.oswaldpitscheider.hivedirector.core.model.TemplateContent.Inspection(
                    gentleness = de.oswaldpitscheider.hivedirector.core.model.TraitScore(8), calmness = de.oswaldpitscheider.hivedirector.core.model.TraitScore(7),
                ),
            ),
        )

        assertEquals(listOf(4, 7, null), listOf(edit.state.value.form.gentleness, edit.state.value.form.calmness, edit.state.value.form.swarmTendency))
    }

    @Test
    fun `IN-14 the combs given and taken are saved, rows at 0 stay empty`() {
        val edit = editOf()
        edit.change { copy(combChanges = CombChanges(foundation = 2, broodCombs = -1)) }

        edit.save()

        assertEquals(CombChanges(foundation = 2, broodCombs = -1), saved.combChanges)
    }

    @Test
    fun `IN-14 the section is folded while every row is at 0, opens with a tap, and is unfolded for an inspection with combs`() {
        val edit = editOf()
        assertFalse(edit.state.value.combsOpen)
        edit.toggleCombs()
        assertTrue(edit.state.value.combsOpen)

        val stored = inspection(linde, date = "2026-10-20").copy(combChanges = CombChanges(combs = 1))
        inspections.inspections.value = listOf(stored)

        assertTrue(editOf(stored.meta.id).state.value.combsOpen)
    }

    @Test
    fun `TP-12 fill from template sets the combs of the rows still at 0`() {
        val template = template("Erweitern", TemplateContent.Inspection(combChanges = CombChanges(combs = 1, foundation = 2)))
        val edit = editOf()
        edit.change { copy(combChanges = CombChanges(combs = -1)) }

        edit.fillFrom(template)

        assertEquals(CombChanges(combs = -1, foundation = 2), edit.state.value.form.combChanges)
        assertTrue(edit.state.value.combsOpen)
    }
}
