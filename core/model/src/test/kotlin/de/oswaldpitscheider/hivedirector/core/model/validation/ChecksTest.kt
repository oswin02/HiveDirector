package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_NOT_POSITIVE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.TITLE_MISSING
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ChecksTest {

    @Test
    fun `a required value that is present can be read when building`() {
        val result = validate {
            val name = required("Hive", NAME_MISSING)
            thenBuild { name.value }
        }

        assertEquals("Hive", result.valid())
    }

    @Test
    fun `a missing required value is reported together with the other errors`() {
        val result = validate {
            val name = required(null as String?, NAME_MISSING)
            check(false, TITLE_MISSING)
            thenBuild { name.value }
        }

        result.assertRejectedWithExactly(NAME_MISSING, TITLE_MISSING)
    }

    @Test
    fun `reading a missing required value is a programming error`() {
        validate {
            val name = required(null as String?, NAME_MISSING)
            assertThrows<IllegalStateException> { name.value }
            thenBuild { }
        }
    }

    @Test
    fun `an accepted valid result can be read when building`() {
        val result = validate {
            val amount = accept(Validated.Valid(42))
            thenBuild { amount.value }
        }

        assertEquals(42, result.valid())
    }

    @Test
    fun `the errors of an accepted invalid result are reported together with the other errors`() {
        val result = validate {
            val amount = accept(Validated.Invalid(setOf(AMOUNT_NOT_POSITIVE)))
            check(false, TITLE_MISSING)
            thenBuild { amount.value }
        }

        result.assertRejectedWithExactly(AMOUNT_NOT_POSITIVE, TITLE_MISSING)
    }
}
