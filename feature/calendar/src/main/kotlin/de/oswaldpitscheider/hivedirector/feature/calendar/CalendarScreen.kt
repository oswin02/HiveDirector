package de.oswaldpitscheider.hivedirector.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.CalendarView
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarKind
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryFilterField
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.MonthGrid
import de.oswaldpitscheider.hivedirector.core.ui.component.NoteChip
import de.oswaldpitscheider.hivedirector.core.ui.component.NoteTone
import de.oswaldpitscheider.hivedirector.core.ui.component.PeriodRow
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.component.colour
import de.oswaldpitscheider.hivedirector.core.ui.component.horizontalSwipe
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** What a tap on an entry opens (CA-13); `:app` maps the ids to the screens of other features. */
internal class CalendarOpeners(
    val event: (UUID) -> Unit,
    val colony: (UUID) -> Unit,
    val treatment: (colonyId: UUID, treatmentId: UUID) -> Unit,
    val assessment: (colonyId: UUID, assessmentId: UUID) -> Unit,
    val task: (UUID) -> Unit,
)

/** The calendar in the area "Due" (CA-06 to CA-14); [dueSwitch] is the switch "Overview | Calendar" at the top. */
@Composable
internal fun CalendarScreen(
    dueSwitch: @Composable () -> Unit,
    onAdd: (LocalDate) -> Unit,
    open: CalendarOpeners,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val agenda = state.view == CalendarView.AGENDA
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.calendar_title)) {
                // CA-07: "Today" goes to the month of today; the symbol of the other view switches to it.
                IconButton(onClick = viewModel::goToToday) { Icon(painterResource(UiR.drawable.ic_today), stringResource(R.string.calendar_today)) }
                IconButton(onClick = { viewModel.showView(if (agenda) CalendarView.MONTH else CalendarView.AGENDA) }) {
                    Icon(
                        painterResource(if (agenda) UiR.drawable.ic_calendar_month else UiR.drawable.ic_view_agenda),
                        stringResource(if (agenda) R.string.calendar_show_month else R.string.calendar_show_agenda),
                    )
                }
                AddAction(stringResource(R.string.calendar_add_event), onClick = { onAdd(state.newEventDay) })
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val locale = LocalConfiguration.current.locales[0]
        // The bottom padding keeps the last row clear of the scan button.
        // CA-19: in the month a swipe sideways does what "Previous" and "Next" do.
        val swipe = Modifier.horizontalSwipe(viewModel::previousMonth, viewModel::nextMonth, enabled = !agenda)
        LazyColumn(Modifier.padding(padding).fillMaxSize().then(swipe), contentPadding = PaddingValues(bottom = 88.dp)) {
            item { dueSwitch() }
            // CA-14: the choices of the due overview.
            item { Box(Modifier.padding(horizontal = 16.dp)) { ApiaryFilterField(state.apiaries, state.apiaryId, viewModel::setApiary) } }
            if (state.canLimitToMine) {
                item {
                    FilterChip(
                        selected = state.onlyMine,
                        onClick = { viewModel.setOnlyMine(!state.onlyMine) },
                        label = { Text(stringResource(R.string.calendar_only_mine)) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            if (agenda) {
                if (state.agenda.isEmpty()) item { EmptyMessage(stringResource(R.string.calendar_empty_agenda)) }
                state.agenda.forEach { day ->
                    item(key = "day/${day.date}") { DayHeading(day.date, locale) }
                    rows(day.date, day.rows, state.expanded, viewModel::toggle, open, locale)
                }
            } else {
                item {
                    val monthName = state.month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                    // CA-08: the calendar looks ahead, so "Next" is never disabled.
                    PeriodRow(
                        label = "$monthName ${state.month.year}",
                        onPrevious = viewModel::previousMonth,
                        onNext = viewModel::nextMonth,
                        canGoNext = true,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                item {
                    val cells = state.weeks.flatten().associateBy { it.date }
                    MonthGrid(
                        weeks = state.weeks.map { week -> week.map { it.date } },
                        month = state.month,
                        today = state.today,
                        selected = state.selectedDay,
                        dots = { cells.getValue(it).dots },
                        onSelect = viewModel::selectDay,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                item(key = "day/${state.selectedDay}") { DayHeading(state.selectedDay, locale) }
                if (state.dayRows.isEmpty()) item { EmptyMessage(stringResource(R.string.calendar_empty_day)) }
                rows(state.selectedDay, state.dayRows, state.expanded, viewModel::toggle, open, locale)
            }
        }
    }
}

/** CA-09: "Mon, 30 November". */
@Composable
private fun DayHeading(day: LocalDate, locale: Locale) {
    Text(
        DateTimeFormatter.ofPattern("EEE, d MMMM", locale).format(day),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

private fun androidx.compose.foundation.lazy.LazyListScope.rows(
    day: LocalDate,
    rows: List<CalendarRow>,
    expanded: Set<String>,
    onToggle: (String) -> Unit,
    open: CalendarOpeners,
    locale: Locale,
) {
    rows.forEach { row ->
        item(key = row.key) {
            if (row.isGroup) GroupCard(row) { onToggle(row.key) } else EntryCard(row, locale) { open.openRow(row) }
        }
        if (row.isGroup && row.key in expanded) {
            items(row.members, key = { "${row.key}/${it.key}" }) { member ->
                Box(Modifier.padding(start = 24.dp)) {
                    // Inside a group an inspection names its colony only.
                    EntryCard(member.copy(subject = null), locale) { open.openRow(member) }
                }
            }
        }
    }
}

/** CA-13: does what a tap does in the due overview. */
private fun CalendarOpeners.openRow(row: CalendarRow) {
    when {
        row.eventId != null -> event(row.eventId)
        row.taskId != null -> task(row.taskId)
        row.treatmentId != null && row.colonyId != null -> treatment(row.colonyId, row.treatmentId)
        row.assessmentId != null && row.colonyId != null -> assessment(row.colonyId, row.assessmentId)
        row.colonyId != null -> colony(row.colonyId)
    }
}

@Composable
private fun KindDot(kind: CalendarKind) {
    Box(Modifier.padding(horizontal = 6.dp).size(12.dp).background(kind.colour(), CircleShape))
}

/** One entry: a dot in the colour of its kind, the headline and the line below it, and the date of an overdue entry (CA-11). */
@Composable
private fun EntryCard(row: CalendarRow, locale: Locale, onClick: () -> Unit) {
    val dates = rememberDateFormatter()
    val headline = when (row.kind) {
        CalendarKind.EVENT, CalendarKind.TASK -> row.title.orEmpty()
        CalendarKind.INSPECTION -> stringResource(R.string.calendar_inspection, colonyLabel(row.title))
        CalendarKind.WITHDRAWAL -> stringResource(R.string.calendar_withdrawal, row.title.orEmpty())
        CalendarKind.OUT_WINTERING -> stringResource(R.string.calendar_out_wintering, row.year ?: 0)
    }
    val time = row.time?.format(DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT))
    val line = listOfNotNull(time, row.subject).joinToString(" · ").ifEmpty { null }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            KindDot(row.kind)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(headline, style = MaterialTheme.typography.bodyLarge)
                line?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            row.overdueSince?.let {
                Spacer(Modifier.width(8.dp))
                NoteChip(stringResource(R.string.calendar_overdue_since, dates.format(it)), NoteTone.ERROR)
            }
        }
    }
}

/** CA-12: inspections, out-winterings or withdrawal ends of one apiary, or the tasks of one group, in one row; a tap shows or hides them. */
@Composable
private fun GroupCard(row: CalendarRow, onClick: () -> Unit) {
    val size = row.members.size
    val (title, line) = if (row.kind == CalendarKind.TASK) {
        row.title.orEmpty() to listOfNotNull(row.subject, pluralStringResource(R.plurals.calendar_group_tasks, size, size)).joinToString(" · ")
    } else {
        (row.title ?: stringResource(R.string.calendar_no_apiary)) to pluralStringResource(
            when (row.kind) {
                CalendarKind.OUT_WINTERING -> R.plurals.calendar_group_out_winterings
                CalendarKind.WITHDRAWAL -> R.plurals.calendar_group_withdrawals
                else -> R.plurals.calendar_group_inspections
            },
            size,
            size,
        )
    }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            KindDot(row.kind)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
