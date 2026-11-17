package de.oswaldpitscheider.hivedirector.core.model.calculation

/** EV-09: the axis of a chart drawn by the app: four equal steps from 0 up to a round number above the largest value. */
object ChartScale {
    private const val STEPS = 4

    /** The values at the lines of the axis, from 0; a range of 0 to 4 when there is nothing to show. */
    fun ticks(max: Long): List<Long> {
        val step = niceStep(maxOf(max, 1L))
        return (0..STEPS).map { it * step }
    }

    /** Where [value] lies on the axis, from 0 (bottom) to 1 (top); outside values are held at the ends. */
    fun fraction(value: Long, ticks: List<Long>): Float = (value.toFloat() / ticks.last().toFloat()).coerceIn(0f, 1f)

    /** The smallest of 1, 2, 2.5, 5 times a power of ten that makes [STEPS] steps reach [max]; whole numbers only. */
    private fun niceStep(max: Long): Long {
        val needed = (max + STEPS - 1) / STEPS
        var power = 1L
        while (true) {
            for (candidate in longArrayOf(power, 2 * power, 5 * power / 2, 5 * power)) {
                // 2.5 × 1 is no whole number; the division gives 2 there, a repeat of the 2 before it.
                if (candidate >= needed) return candidate
            }
            power *= 10
        }
    }
}
