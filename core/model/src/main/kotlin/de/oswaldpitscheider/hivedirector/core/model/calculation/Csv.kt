package de.oswaldpitscheider.hivedirector.core.model.calculation

/** The text of one CSV field and the bytes of a CSV file. */
object Csv {
    /** A CSV file in UTF-8 with the byte order mark, without which a spreadsheet may read umlauts wrongly. */
    fun fileBytes(content: String): ByteArray = (BYTE_ORDER_MARK + content).toByteArray(Charsets.UTF_8)

    private const val BYTE_ORDER_MARK = "\uFEFF"

    /** Quotes text with a comma, a quote or a line break; a spreadsheet would run text that starts like a formula, so it gets a '. */
    internal fun field(text: String): String {
        val safe = if (text.isNotEmpty() && text[0] in FORMULA_START) "'$text" else text
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }

    private val FORMULA_START = charArrayOf('=', '+', '-', '@', '\t', '\r')
}
