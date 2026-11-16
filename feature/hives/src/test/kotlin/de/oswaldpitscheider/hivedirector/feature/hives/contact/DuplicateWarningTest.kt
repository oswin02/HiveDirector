package de.oswaldpitscheider.hivedirector.feature.hives.contact

import de.oswaldpitscheider.hivedirector.core.testing.contact
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// AC-04: a number another contact has is warned about once; the same number again is taken anyway.
class DuplicateWarningTest {

    private val anna = contact(name = "Anna Huber", phone = "0471 123456")
    private val form = ContactForm(name = "Hof", phone = "0471-123456")

    @Test
    fun `AC-04 a number of another contact warns with that contact's name`() {
        val warning = DuplicateWarning().check(form, listOf(anna), except = null)

        assertEquals(DuplicateWarning(duplicateOf = "Anna Huber", warnedFor = "0471-123456"), warning)
    }

    @Test
    fun `AC-04 the same number again is taken without a second warning`() {
        val warned = DuplicateWarning().check(form, listOf(anna), except = null)!!

        assertNull(warned.check(form, listOf(anna), except = null))
    }

    @Test
    fun `AC-04 the contact itself and a new number are no duplicate`() {
        assertNull(DuplicateWarning().check(form, listOf(anna), except = anna.meta.id))
        assertNull(DuplicateWarning().check(form.copy(phone = "0471 999999"), listOf(anna), except = null))
    }

    @Test
    fun `AC-04 the warning shows only while the number is the one warned about`() {
        val warned = DuplicateWarning(duplicateOf = "Anna Huber", warnedFor = "0471-123456")

        assertEquals(warned, warned.afterEdit("0471-123456"))
        assertEquals(DuplicateWarning(duplicateOf = null, warnedFor = "0471-123456"), warned.afterEdit("0471 12345"))
    }
}
