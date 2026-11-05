package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// TP-10: the quick actions of the colony detail.
class QuickActionsTest {

    private fun template(name: String, quickAction: Boolean) =
        Template(testMeta(), name, position = 0, quickAction = quickAction, content = TemplateContent.Task(name))

    private fun names(templates: List<Template>) = templates.map { it.name }

    @Test
    fun `TP-10 only the templates marked as quick action are shown, in the order of the templates`() {
        val list = listOf(template("A", true), template("B", false), template("C", true))

        val actions = QuickActions.of(list)

        assertEquals(listOf("A", "C"), names(actions.shown))
        assertEquals(emptyList<String>(), names(actions.more))
    }

    @Test
    fun `TP-10 at most four buttons are shown, the others are offered under more actions`() {
        val list = ('A'..'F').map { template("$it", true) }

        val actions = QuickActions.of(list)

        assertEquals(listOf("A", "B", "C", "D"), names(actions.shown))
        assertEquals(listOf("E", "F"), names(actions.more))
    }

    @Test
    fun `TP-10 exactly four are all shown, without a more actions button`() {
        val actions = QuickActions.of(('A'..'D').map { template("$it", true) })

        assertEquals(4, actions.shown.size)
        assertEquals(false, actions.hasMore)
    }

    @Test
    fun `TP-10 no quick action marked means nothing is shown`() {
        val actions = QuickActions.of(listOf(template("A", false)))

        assertEquals(emptyList<String>(), names(actions.shown))
        assertEquals(true, actions.isEmpty)
    }
}
