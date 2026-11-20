package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateContentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomTemplateRepositoryTest : DatabaseTest() {

    private val templates by lazy { RoomTemplateRepository(db, clock, ids, devices) }

    private val oxalic = TreatmentTemplateInput(product = "Oxalic acid", withdrawalDays = 0)

    private suspend fun create(name: String, content: TemplateContentInput = oxalic): Template =
        (templates.create(TemplateInput(name, content = content)) as WriteResult.Saved).value

    private suspend fun names() = templates.observeAll().first().map { it.name }

    @Test
    fun `TP-01 templates are added at the end of the list, read back and edited`() = runTest {
        val trickle = create("Trickle")
        create("Super", TaskTemplateInput("Add honey super", dueInDays = 7))
        create("Short", InspectionTemplateInput(queenSeen = true))

        assertEquals(listOf("Trickle", "Super", "Short"), names())
        assertEquals(listOf(0, 1, 2), templates.observeAll().first().map { it.position })
        assertEquals(trickle, templates.find(trickle.meta.id))

        val edited = (templates.update(trickle.meta.id, TemplateInput("Trickle 50 ml", quickAction = true, content = oxalic)) as WriteResult.Saved).value
        assertEquals(2, edited.meta.version)
        assertEquals(0, edited.position)
        assertEquals(edited, templates.observeAll().first().first())
    }

    @Test
    fun `TP-01 a name another live template has is rejected, ignoring case, its own name is not`() = runTest {
        val trickle = create("Trickle")
        val superTemplate = create("Super", TaskTemplateInput("Add honey super"))
        val taken = WriteResult.Rejected(setOf(ValidationError.TEMPLATE_NAME_TAKEN))

        assertEquals(taken, templates.create(TemplateInput(" trickle ", content = oxalic)))
        assertEquals(taken, templates.update(superTemplate.meta.id, TemplateInput("TRICKLE", content = TaskTemplateInput("x"))))
        assertEquals("trickle", (templates.update(trickle.meta.id, TemplateInput("trickle", content = oxalic)) as WriteResult.Saved).value.name)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), templates.create(TemplateInput(" ", content = oxalic)))
    }

    @Test
    fun `TP-01 the kind of a template does not change after saving`() = runTest {
        val trickle = create("Trickle")

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.TEMPLATE_KIND_CHANGED)),
            templates.update(trickle.meta.id, TemplateInput("Trickle", content = TaskTemplateInput("x"))),
        )
    }

    @Test
    fun `TP-01 the order is set by the beekeeper, and only moved templates change`() = runTest {
        val a = create("A")
        val b = create("B")
        val c = create("C")

        templates.reorder(listOf(c.meta.id, a.meta.id, b.meta.id))

        val list = templates.observeAll().first()
        assertEquals(listOf("C", "A", "B"), list.map { it.name })
        assertEquals(listOf(0, 1, 2), list.map { it.position })
        assertEquals(listOf(2, 2, 2), list.map { it.meta.version })
        // Unchanged positions keep their version.
        templates.reorder(listOf(c.meta.id, a.meta.id, b.meta.id))
        assertEquals(listOf(2, 2, 2), templates.observeAll().first().map { it.meta.version })
    }

    @Test
    fun `TP-01 equal positions, as after a sync, are sorted by name`() = runTest {
        val b = create("B 10")
        val a = create("B 2")
        templates.reorder(listOf(b.meta.id, a.meta.id))
        db.openHelper.writableDatabase.execSQL("UPDATE template SET position = 0")

        assertEquals(listOf("B 2", "B 10"), names())
    }

    @Test
    fun `TP-01 a deleted template is gone and its name is free again`() = runTest {
        val trickle = create("Trickle")

        assertEquals(WriteResult.Saved(Unit), templates.delete(trickle.meta.id))

        assertEquals(emptyList<String>(), names())
        assertNull(templates.find(trickle.meta.id))
        assertEquals(WriteResult.NotFound, templates.delete(trickle.meta.id))
        create("Trickle")
    }

    @Test
    fun `BT-03 an inspection template keeps its breeding traits`() = runTest {
        val template = create("Traits", InspectionTemplateInput(gentleness = 8, swarmTendency = 6))

        val read = templates.find(template.meta.id)?.content as TemplateContent.Inspection
        assertEquals(listOf(8, null, 6), listOf(read.gentleness?.halves, read.calmness?.halves, read.swarmTendency?.halves))
    }

    @Test
    fun `TP-04 an inspection template keeps its combs given and taken`() = runTest {
        val template = create("Erweitern", InspectionTemplateInput(combChanges = CombChanges(foundation = 1, foodCombs = -2)))

        val read = templates.find(template.meta.id)?.content as TemplateContent.Inspection
        assertEquals(CombChanges(foundation = 1, foodCombs = -2), read.combChanges)
    }
}
