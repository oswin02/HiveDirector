package de.oswaldpitscheider.hivedirector.core.model.calculation

/** EV-10: a table of the evaluations as CSV, the header row first, as the screen shows it. */
object EvaluationCsv {
    fun of(rows: List<List<String>>): String = rows.joinToString("") { row -> row.joinToString(",") { Csv.field(it) } + "\n" }
}
