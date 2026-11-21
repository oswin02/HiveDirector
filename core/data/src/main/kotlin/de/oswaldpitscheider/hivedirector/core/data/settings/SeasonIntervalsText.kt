package de.oswaldpitscheider.hivedirector.core.data.settings

import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonPeriod
import java.time.MonthDay
import java.time.format.DateTimeFormatter

/** Season intervals as text, e.g. `04-01:7,08-01:14,11-01:rest`; `rest` is a winter rest (data model, "Device-Local Data", RM-41). */
internal object SeasonIntervalsText {
    private val START = DateTimeFormatter.ofPattern("MM-dd")
    private const val REST = "rest"

    fun format(value: SeasonIntervals): String =
        value.periods.joinToString(",") { "${it.start.format(START)}:${it.intervalDays ?: REST}" }

    /** Null for text that is not a valid season setting. */
    fun parse(text: String): SeasonIntervals? = runCatching {
        SeasonIntervals(
            text.split(",").map { part ->
                val (start, days) = part.split(":").also { require(it.size == 2) }
                SeasonPeriod(MonthDay.parse("--$start"), if (days == REST) null else days.toInt())
            },
        )
    }.getOrNull()
}
