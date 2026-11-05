package de.oswaldpitscheider.hivedirector.feature.templates.list

import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.template
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class TemplateListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val templates = FakeTemplateRepository()
    private val a = template("A", position = 0)
    private val b = template("B", position = 1)
    private val c = template("C", position = 2)

    init {
        templates.templates.value = listOf(c, a, b)
    }

    private val list by lazy { TemplateListViewModel(templates) }

    private fun names() = list.state.value.templates.map { it.name }

    @Test
    fun `TP-01 the templates are listed in their order`() {
        assertEquals(listOf("A", "B", "C"), names())
    }

    @Test
    fun `TP-01 a template moves up or down, the first does not move up, the last not down`() {
        list.moveUp(c.meta.id)
        assertEquals(listOf("A", "C", "B"), names())

        list.moveDown(a.meta.id)
        assertEquals(listOf("C", "A", "B"), names())

        list.moveUp(c.meta.id)
        list.moveDown(b.meta.id)
        assertEquals(listOf("C", "A", "B"), names())
    }

    @Test
    fun `TP-10 a template is marked as quick action in the list`() {
        list.setQuickAction(b.meta.id, true)

        assertTrue(list.state.value.templates.single { it.name == "B" }.quickAction)
    }
}
