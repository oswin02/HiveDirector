package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AGENT_INVALID
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.CLEANING_EMPTY
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.UUID

class HarvestCleaningInputTest {

    private val person = UUID.randomUUID()

    private fun input(
        cleaned: Set<CleaningItem> = setOf(CleaningItem.EQUIPMENT, CleaningItem.ROOM),
        checked: Set<CleaningCheck> = emptySet(),
        agent: String? = " Geschirrspülmittel ",
        date: java.time.LocalDate = TODAY,
    ) = HarvestCleaningInput(date, cleaned, checked, agent, person, " nach dem Schleudern ")

    @Test
    fun `HQ-13 a cleaning has a date, what was cleaned and checked, the agent, the person and notes`() {
        val cleaning = input(checked = setOf(CleaningCheck.RUST, CleaningCheck.LIDS)).toEntity(testMeta(), TODAY).valid()

        assertEquals(TODAY, cleaning.date)
        assertEquals(setOf(CleaningItem.EQUIPMENT, CleaningItem.ROOM), cleaning.cleaned)
        assertEquals(setOf(CleaningCheck.RUST, CleaningCheck.LIDS), cleaning.checked)
        assertEquals(listOf("Geschirrspülmittel", person, "nach dem Schleudern"), listOf(cleaning.agent, cleaning.personId, cleaning.notes))
    }

    @Test
    fun `HQ-13 at least one item is cleaned or checked`() {
        input(cleaned = emptySet(), checked = emptySet(), agent = null).toEntity(testMeta(), TODAY).assertRejectedWithExactly(CLEANING_EMPTY)
    }

    @Test
    fun `HQ-13 a check alone needs no agent, a cleaned item does`() {
        val check = input(cleaned = emptySet(), checked = setOf(CleaningCheck.WASTE_BIN), agent = null).toEntity(testMeta(), TODAY).valid()
        assertNull(check.agent)

        input(agent = null).toEntity(testMeta(), TODAY).assertRejectedWithExactly(AGENT_INVALID)
        input(agent = "   ").toEntity(testMeta(), TODAY).assertRejectedWithExactly(AGENT_INVALID)
    }

    @Test
    fun `HQ-13 the agent is 1 to 60 characters, the date is not in the future`() {
        assertEquals(60, input(agent = "a".repeat(60)).toEntity(testMeta(), TODAY).valid().agent?.length)
        input(agent = "a".repeat(61)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(AGENT_INVALID)
        input(date = TODAY.plusDays(1)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(DATE_IN_FUTURE)
    }

    @Test
    fun `HQ-13 the items are stored by stable codes`() {
        CleaningItem.entries.forEach { assertEquals(it, CleaningItem.fromCode(it.code)) }
        CleaningCheck.entries.forEach { assertEquals(it, CleaningCheck.fromCode(it.code)) }
        assertNull(CleaningItem.fromCode("X"))
        assertEquals("EQUIPMENT,JARS", CleaningItem.join(setOf(CleaningItem.JARS, CleaningItem.EQUIPMENT)).let { it.split(',').sorted().joinToString(",") })
        assertEquals(setOf(CleaningItem.ROOM, CleaningItem.OTHER), CleaningItem.parse("OTHER,ROOM,UNKNOWN"))
        assertEquals(emptySet<CleaningItem>(), CleaningItem.parse(""))
    }
}
