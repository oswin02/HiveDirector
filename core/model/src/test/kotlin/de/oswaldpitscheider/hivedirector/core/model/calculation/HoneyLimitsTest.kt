package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue.CONDUCTIVITY
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue.DIASTASE
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue.FREE_ACIDS
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue.HMF
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue.INSOLUBLE
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue.SUCROSE
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue.SUGAR_SUM
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue.WATER
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.QualityClass.BLOSSOM
import de.oswaldpitscheider.hivedirector.core.model.QualityClass.CHESTNUT
import de.oswaldpitscheider.hivedirector.core.model.QualityClass.HEATHER
import de.oswaldpitscheider.hivedirector.core.model.QualityClass.HONEYDEW
import de.oswaldpitscheider.hivedirector.core.model.QualityClass.LINDEN
import de.oswaldpitscheider.hivedirector.core.model.QualityClass.LOW_ENZYME
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class HoneyLimitsTest {

    private fun limit(value: HoneyValue, cls: QualityClass?, mark: Boolean) = HoneyLimits.limit(value, cls, mark)

    @ParameterizedTest(name = "{0} {1} mark={2}: min {3} max {4}")
    @CsvSource(
        // With the mark: the Pflichtenheft
        "WATER, , true, , 18500",
        "WATER, BLOSSOM, true, , 18500",
        "WATER, HEATHER, true, , 20000",
        "HMF, , true, , 15000",
        "HMF, LOW_ENZYME, true, , 25000",
        "DIASTASE, , true, 8000, ",
        "DIASTASE, LOW_ENZYME, true, 8000, ",
        "SUGAR_SUM, , true, 60000, ",
        "SUGAR_SUM, CHESTNUT, true, 60000, ",
        "SUGAR_SUM, HONEYDEW, true, 45000, ",
        "SUCROSE, , true, , 5000",
        "INSOLUBLE, , true, , 100",
        "FREE_ACIDS, , true, , 50000",
        "CONDUCTIVITY, , true, , 800",
        "CONDUCTIVITY, HONEYDEW, true, 800, ",
        "CONDUCTIVITY, CHESTNUT, true, 800, ",
        // Without the mark: the law, which differs for water, HMF and diastase of honey low in enzymes
        "WATER, , false, , 20000",
        "WATER, HEATHER, false, , 23000",
        "HMF, , false, , 40000",
        "HMF, LOW_ENZYME, false, , 80000",
        "DIASTASE, , false, 8000, ",
        "DIASTASE, LOW_ENZYME, false, 3000, ",
        "SUGAR_SUM, HONEYDEW, false, 45000, ",
        "SUCROSE, , false, , 5000",
        "CONDUCTIVITY, , false, , 800",
    )
    fun `HQ-02 the limits follow the class and the mark`(value: HoneyValue, cls: QualityClass?, mark: Boolean, min: Int?, max: Int?) {
        assertEquals(HoneyLimit(min, max), limit(value, cls, mark))
    }

    @Test
    fun `HQ-02 linden and heather honey have no limit for the conductivity`() {
        assertNull(limit(CONDUCTIVITY, LINDEN, true))
        assertNull(limit(CONDUCTIVITY, HEATHER, false))
    }

    @Test
    fun `HQ-02 every value has a limit for a batch without a class`() {
        HoneyValue.entries.forEach { value -> listOf(true, false).forEach { mark -> assertEquals(true, limit(value, null, mark) != null, "$value $mark") } }
    }

    @Test
    fun `HQ-04 a value is within, too high or too low, or has no limit`() {
        assertEquals(Verdict.WITHIN, HoneyLimits.verdict(WATER, 18_500, BLOSSOM, true))
        assertEquals(Verdict.TOO_HIGH, HoneyLimits.verdict(WATER, 18_600, BLOSSOM, true))
        assertEquals(Verdict.WITHIN, HoneyLimits.verdict(WATER, 18_600, BLOSSOM, false))
        assertEquals(Verdict.TOO_LOW, HoneyLimits.verdict(DIASTASE, 7_900, null, true))
        assertEquals(Verdict.WITHIN, HoneyLimits.verdict(DIASTASE, 3_000, LOW_ENZYME, false))
        assertEquals(Verdict.TOO_LOW, HoneyLimits.verdict(CONDUCTIVITY, 700, CHESTNUT, true))
        assertEquals(Verdict.NO_LIMIT, HoneyLimits.verdict(CONDUCTIVITY, 1_500, LINDEN, true))
        assertEquals(Verdict.TOO_HIGH, HoneyLimits.verdict(INSOLUBLE, 101, null, true))
        assertEquals(Verdict.WITHIN, HoneyLimits.verdict(FREE_ACIDS, 50_000, null, true))
        assertEquals(Verdict.TOO_HIGH, HoneyLimits.verdict(SUCROSE, 5_001, null, false))
        assertEquals(Verdict.TOO_LOW, HoneyLimits.verdict(SUGAR_SUM, 44_999, HONEYDEW, true))
        assertEquals(Verdict.WITHIN, HoneyLimits.verdict(HMF, 25_000, LOW_ENZYME, true))
    }

    @Test
    fun `HQ-01 the class is stored by a stable code`() {
        QualityClass.entries.forEach { assertEquals(it, QualityClass.fromCode(it.code)) }
        assertNull(QualityClass.fromCode("UNKNOWN"))
    }
}
