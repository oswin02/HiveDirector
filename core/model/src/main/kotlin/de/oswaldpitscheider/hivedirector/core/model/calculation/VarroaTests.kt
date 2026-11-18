package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest

/** BT-09, BT-10: the values calculated from a test; none of them is stored. */
object VarroaTests {
    /** Bees per 10 g of bees (guide 2.8). */
    const val BEES_PER_TEN_GRAMS = 100

    /** BT-09: the share of cleared cells in percent, rounded to one place. */
    fun clearedPercent(test: NeedleTest): Double = roundedToOnePlace(test.cellsCleared * 100.0 / test.cellsTested)

    /** BT-10: the weight of the bees in tenths of a gram. */
    fun beeWeightTenths(test: SugarTest): Int = test.grossWeightTenths - test.emptyWeightTenths

    /** BT-10: the number of bees, rounded to a whole number. */
    fun bees(test: SugarTest): Int = Math.round(beeWeightTenths(test) * BEES_PER_TEN_GRAMS / 100.0).toInt()

    /** BT-10: mites per 100 bees in percent, rounded to one place; null without bees. */
    fun infestationPercent(test: SugarTest): Double? {
        val bees = bees(test)
        return if (bees == 0) null else roundedToOnePlace(test.mites * 100.0 / bees)
    }

    private fun roundedToOnePlace(value: Double): Double = Math.round(value * 10) / 10.0
}
