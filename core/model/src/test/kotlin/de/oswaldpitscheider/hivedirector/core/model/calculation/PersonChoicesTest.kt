package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PersonChoicesTest {

    private val anna = Person(testMeta(), "Anna")
    private val otto = Person(testMeta(), "Otto", active = false)

    @Test
    fun `WA-01 inactive people are not offered, unless the record has them already`() {
        assertEquals(listOf(anna), PersonChoices.of(listOf(anna, otto), selected = null))
        assertEquals(listOf(anna, otto), PersonChoices.of(listOf(anna, otto), selected = otto.meta.id))
    }

    @Test
    fun `WA-02 a person field offers nobody first`() {
        assertEquals(listOf(null to "", anna.meta.id to "Anna"), PersonChoices.options(listOf(anna, otto), selected = null))
    }
}
