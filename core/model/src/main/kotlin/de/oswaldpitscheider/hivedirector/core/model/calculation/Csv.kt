package de.oswaldpitscheider.hivedirector.core.model.calculation

/** The text of one CSV field. */
internal object Csv {
    /** Quotes text with a comma, a quote or a line break; a spreadsheet would run text that starts like a formula, so it gets a '. */
    fun field(text: String): String {
        val safe = if (text.isNotEmpty() && text[0] in FORMULA_START) "'$text" else text
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }

    private val FORMULA_START = charArrayOf('=', '+', '-', '@', '\t', '\r')
}
