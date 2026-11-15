package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.QualityClass

/** A limit in thousandths of the unit of its value; [min] and [max] are inclusive. */
data class HoneyLimit(val min: Int? = null, val max: Int? = null)

/** HQ-04: how a value stands against its limit. */
enum class Verdict { WITHIN, TOO_HIGH, TOO_LOW, NO_LIMIT }

/**
 * HQ-02, ADR 0074: the limits of the Pflichtenheft Honig of the Qualitätszeichen Südtirol (Dekret 21152/2018) with the
 * mark, the legal ones without it. A batch without a class gets the general limits.
 */
object HoneyLimits {
    fun limit(value: HoneyValue, qualityClass: QualityClass?, mark: Boolean): HoneyLimit? = when (value) {
        HoneyValue.WATER -> when {
            qualityClass == QualityClass.HEATHER -> HoneyLimit(max = if (mark) 20_000 else 23_000)
            else -> HoneyLimit(max = if (mark) 18_500 else 20_000)
        }
        HoneyValue.HMF -> when {
            qualityClass == QualityClass.LOW_ENZYME -> HoneyLimit(max = if (mark) 25_000 else 80_000)
            else -> HoneyLimit(max = if (mark) 15_000 else 40_000)
        }
        HoneyValue.DIASTASE -> HoneyLimit(min = if (!mark && qualityClass == QualityClass.LOW_ENZYME) 3_000 else 8_000)
        HoneyValue.SUGAR_SUM -> HoneyLimit(min = if (qualityClass == QualityClass.HONEYDEW) 45_000 else 60_000)
        HoneyValue.SUCROSE -> HoneyLimit(max = 5_000)
        HoneyValue.INSOLUBLE -> HoneyLimit(max = 100)
        HoneyValue.FREE_ACIDS -> HoneyLimit(max = 50_000)
        HoneyValue.CONDUCTIVITY -> when (qualityClass) {
            QualityClass.LINDEN, QualityClass.HEATHER -> null
            QualityClass.HONEYDEW, QualityClass.CHESTNUT -> HoneyLimit(min = 800)
            else -> HoneyLimit(max = 800)
        }
    }

    fun verdict(value: HoneyValue, milli: Int, qualityClass: QualityClass?, mark: Boolean): Verdict {
        val limit = limit(value, qualityClass, mark) ?: return Verdict.NO_LIMIT
        return when {
            limit.max != null && milli > limit.max -> Verdict.TOO_HIGH
            limit.min != null && milli < limit.min -> Verdict.TOO_LOW
            else -> Verdict.WITHIN
        }
    }
}
