package de.oswaldpitscheider.hivedirector.core.model.calculation

/** The buttons "+" and "−" of a whole-number field (HV-13). */
object WholeNumberSteps {
    /**
     * [delta] more or fewer than the number in [text], kept within [range]; an empty or invalid field counts as 0, so "+" gives
     * the lowest number of [range]. "−" on an empty or invalid field changes nothing.
     */
    fun step(text: String, delta: Int, range: IntRange): String {
        val current = text.trim().toIntOrNull()
        if (current == null && delta < 0) return text
        return ((current ?: 0) + delta).coerceIn(range).toString()
    }
}
