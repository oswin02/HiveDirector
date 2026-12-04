package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationHint
import de.oswaldpitscheider.hivedirector.core.ui.component.WarningText
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** The title of a section of a page in `titleMedium` (docs/05-ui/ui-patterns.md, "Long pages"). */
@Composable
internal fun Section(title: String) {
    HorizontalDivider(Modifier.padding(top = 16.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

internal fun weekdayName(day: DayOfWeek): String = day.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())

/** RS-23: first and last day of the season, as far as they are entered, or null. */
@Composable
internal fun seasonText(start: LocalDate?, end: LocalDate?): String? {
    val dates = rememberDateFormatter()
    return when {
        start != null && end != null -> stringResource(R.string.rearing_station_season_range, dates.format(start), dates.format(end))
        start != null -> stringResource(R.string.rearing_station_season_from, dates.format(start))
        end != null -> stringResource(R.string.rearing_station_season_until, dates.format(end))
        else -> null
    }
}

/** RS-25, RS-27: the weekly opening times and the single opening dates, one per line. */
@Composable
internal fun OpeningTimes(station: MatingStation) {
    val dates = rememberDateFormatter()
    val times = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }

    @Composable
    fun hours(from: LocalTime, to: LocalTime) = stringResource(R.string.rearing_station_hours, times.format(from), times.format(to))
    val lines = station.openings.map { stringResource(R.string.rearing_station_opening, weekdayName(it.weekday), hours(it.from, it.to)) } +
        station.openingDates.map { stringResource(R.string.rearing_station_opening, dates.format(it.date), hours(it.from, it.to)) }
    if (lines.isEmpty()) Text(stringResource(R.string.rearing_station_openings_none), style = MaterialTheme.typography.bodyMedium)
    lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp)) }
}

/** RS-29: the hint about the days at the mating station; on the form it says that saving stays possible (LF-24). */
@Composable
internal fun StationNoticeText(notice: StationNotice?, onForm: Boolean) {
    if (notice == null) return
    val text = when (notice.hint) {
        StationHint.NO_BRINGING_DAY -> stringResource(R.string.rearing_station_no_bringing)
        StationHint.FETCHING_EARLY -> stringResource(R.string.rearing_station_fetching_early, notice.wait)
        StationHint.NO_FETCHING_DAY -> stringResource(R.string.rearing_station_no_fetching)
    }
    WarningText(text, savingNote = onForm)
}
