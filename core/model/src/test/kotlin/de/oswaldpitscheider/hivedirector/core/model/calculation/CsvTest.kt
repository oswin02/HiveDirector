package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test

class CsvTest {
    @Test
    fun `MO-09 TT-07 VL-08 SA-12 EV-10 a CSV file starts with the byte order mark, so a spreadsheet reads it as UTF-8`() {
        val bytes = Csv.fileBytes("Völkerzahl,2\r\n")

        assertArrayEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "Völkerzahl,2\r\n".toByteArray(Charsets.UTF_8), bytes)
    }
}
