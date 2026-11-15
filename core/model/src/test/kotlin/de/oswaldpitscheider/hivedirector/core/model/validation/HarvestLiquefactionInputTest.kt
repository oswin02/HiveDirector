package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.TEMPERATURE_OUT_OF_RANGE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

class HarvestLiquefactionInputTest {

    private val batch = UUID.randomUUID()

    private fun input(honey: String = "38", device: String? = " Auftaugerät A ", deviceTemp: String = "45", date: java.time.LocalDate = TODAY) =
        HarvestLiquefactionInput(batch, date, honey, device, deviceTemp, " warm ")

    @Test
    fun `HQ-09 a re-liquefying has a date, the temperature in the honey, the device with its temperature, and notes`() {
        val liquefaction = input().toEntity(testMeta(), TODAY).valid()

        assertEquals(listOf(batch, TODAY, 38, "Auftaugerät A", 45, "warm"), listOf(liquefaction.batchId, liquefaction.date, liquefaction.honeyCelsius, liquefaction.device, liquefaction.deviceCelsius, liquefaction.notes))
    }

    @Test
    fun `HQ-09 the device and its temperature are optional`() {
        val liquefaction = input(device = null, deviceTemp = "").toEntity(testMeta(), TODAY).valid()

        assertEquals(listOf(null, null), listOf(liquefaction.device, liquefaction.deviceCelsius))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "19", "101", "abc", "38,5", "-5"])
    fun `HQ-09 the temperature in the honey is a whole number from 20 to 100`(text: String) {
        input(honey = text).toEntity(testMeta(), TODAY).assertRejectedWithExactly(TEMPERATURE_OUT_OF_RANGE)
    }

    @Test
    fun `HQ-09 the temperature of the device is from 20 to 100 when given, the date is not in the future`() {
        input(deviceTemp = "120").toEntity(testMeta(), TODAY).assertRejectedWithExactly(TEMPERATURE_OUT_OF_RANGE)
        assertEquals(20, input(honey = "20", deviceTemp = "20").toEntity(testMeta(), TODAY).valid().honeyCelsius)
        assertEquals(100, input(honey = "100").toEntity(testMeta(), TODAY).valid().honeyCelsius)
        input(date = TODAY.plusDays(1)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(DATE_IN_FUTURE)
        assertNull(input(device = "  ").toEntity(testMeta(), TODAY).valid().device)
    }
}
