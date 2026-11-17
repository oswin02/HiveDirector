package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// EV-10: every table can be shared as CSV.
class EvaluationCsvTest {

    @Test
    fun `EV-10 the CSV has the header first and one line per row`() {
        val csv = EvaluationCsv.of(listOf(listOf("Apiary", "Kilograms"), listOf("Wiese", "12,5 kg"), listOf("Wald", "8 kg")))

        assertEquals("Apiary,Kilograms\nWiese,\"12,5 kg\"\nWald,8 kg\n", csv)
    }

    @Test
    fun `EV-10 text with quotes or line breaks is quoted and text that looks like a formula is made safe`() {
        val csv = EvaluationCsv.of(listOf(listOf("Name"), listOf("Sie sagte \"hallo\""), listOf("=SUM(A1)"), listOf("zwei\nZeilen")))

        assertEquals("Name\n\"Sie sagte \"\"hallo\"\"\"\n'=SUM(A1)\n\"zwei\nZeilen\"\n", csv)
    }

    @Test
    fun `EV-10 a table without rows is the header alone`() {
        assertEquals("A,B\n", EvaluationCsv.of(listOf(listOf("A", "B"))))
    }
}
