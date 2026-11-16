package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_TOO_LONG
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.PHONE_INVALID
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.PHONE_MISSING
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

// AC-01, AC-04: a contact of an apiary and the warning for a number that another contact already has.
class ContactInputTest {

    @Test
    fun `AC-01 name, number and notes are trimmed and empty notes become null`() {
        val contact = ContactInput(" Anna Huber ", " +39 0471 123456 ", "  ").toEntity(testMeta()).valid()

        assertEquals("Anna Huber", contact.name)
        assertEquals("+39 0471 123456", contact.phone)
        assertNull(contact.notes)
        assertEquals("Lets the meadow", ContactInput("Anna", "123", " Lets the meadow ").toEntity(testMeta()).valid().notes)
    }

    @Test
    fun `AC-01 a contact cannot be saved without name or number`() {
        ContactInput("  ", "123").toEntity(testMeta()).assertRejectedWithExactly(NAME_MISSING)
        ContactInput("Anna", "  ").toEntity(testMeta()).assertRejectedWithExactly(PHONE_MISSING)
        ContactInput("", "").toEntity(testMeta()).assertRejectedWithExactly(NAME_MISSING, PHONE_MISSING)
    }

    @Test
    fun `AC-01 the name is 1 to 60 characters after trimming`() {
        ContactInput("a".repeat(60), "123").toEntity(testMeta()).valid()
        ContactInput(" " + "a".repeat(60) + " ", "123").toEntity(testMeta()).valid()
        ContactInput("a".repeat(61), "123").toEntity(testMeta()).assertRejectedWithExactly(NAME_TOO_LONG)
    }

    @ParameterizedTest
    @ValueSource(strings = ["123", "+39 0471 123456", "(0471) 12-34/56", "0039-333-1234567"])
    fun `AC-01 a number with at least 3 digits of digits, spaces and the signs is accepted`(phone: String) {
        ContactInput("Anna", phone).toEntity(testMeta()).valid()
    }

    @ParameterizedTest
    @ValueSource(strings = ["12", "+ - ( ) /", "0471 12345a", "0471.123456", "#123"])
    fun `AC-01 a number with fewer than 3 digits or other characters is refused`(phone: String) {
        ContactInput("Anna", phone).toEntity(testMeta()).assertRejectedWithExactly(PHONE_INVALID)
    }

    @Test
    fun `AC-01 the number has at most 30 characters`() {
        ContactInput("Anna", "1".repeat(30)).toEntity(testMeta()).valid()
        ContactInput("Anna", "1".repeat(31)).toEntity(testMeta()).assertRejectedWithExactly(PHONE_INVALID)
    }

    @Test
    fun `AC-04 another contact with the same digits is found, ignoring spaces and signs`() {
        val anna = contact("Anna", "+39 0471 123456")
        val bert = contact("Bert", "0471 999")

        assertEquals(anna, Contact.withSamePhone(listOf(anna, bert), "39-0471-12 34 56", except = null))
        assertNull(Contact.withSamePhone(listOf(anna, bert), "0471 123456", except = null))
    }

    @Test
    fun `AC-04 the contact being edited is not a duplicate of itself, and deleted contacts are ignored`() {
        val anna = contact("Anna", "0471 123456")
        val gone = contact("Gone", "0471 999").let { it.copy(meta = it.meta.copy(deletedAt = it.meta.updatedAt)) }

        assertNull(Contact.withSamePhone(listOf(anna), "0471123456", except = anna.meta.id))
        assertNull(Contact.withSamePhone(listOf(gone), "0471 999", except = null))
    }

    private fun contact(name: String, phone: String) =
        ContactInput(name, phone).toEntity(testMeta()).valid()
}
