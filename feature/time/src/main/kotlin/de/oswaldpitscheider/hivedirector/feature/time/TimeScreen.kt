package de.oswaldpitscheider.hivedirector.feature.time

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.io.File
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

/** The working time of a month or a year with totals, the timer and the CSV export (TT-03 to TT-08). */
@Composable
internal fun TimeScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    onTimerStopped: (TimerPrefill) -> Unit,
    viewModel: TimeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // TT-03: a stopped timer opens the form of the entry, once.
    LaunchedEffect(state.stopped) {
        state.stopped?.let {
            viewModel.prefillHandled()
            onTimerStopped(it)
        }
    }
    // TT-07: the finished CSV goes to the share sheet, once; a failure says so.
    LaunchedEffect(state.shareAddress) {
        state.shareAddress?.let { path ->
            shareCsv(context, File(path))
            viewModel.shared()
        }
    }
    LaunchedEffect(state.exportFailed) {
        if (state.exportFailed) {
            Toast.makeText(context, R.string.time_export_failed, Toast.LENGTH_LONG).show()
            viewModel.shared()
        }
    }
    ReadableScaffold(
        topBar = { AppTopBar(stringResource(R.string.time_title), onBack = onBack, actions = { TextButton(onClick = viewModel::export) { Text(stringResource(R.string.time_export)) } }) },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.noticeVisible) item { Notice(viewModel::dismissNotice) }
            item { TimerCard(state, viewModel::startTimer, viewModel::stopTimer) }
            item { Period(state, viewModel) }
            item { Totals(state) }
            item {
                Button(onClick = onAdd, enabled = state.canAdd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.time_add)) }
                if (state.thisIsMeMissing) Text(stringResource(R.string.time_this_is_me), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }
            if (state.rows.isEmpty()) {
                item { Text(stringResource(R.string.time_empty), style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(state.rows, key = { it.entry.meta.id }) { row -> EntryRow(row, showPerson = state.personOptions.isNotEmpty() || state.filter == PersonFilter.All, onClick = { onOpen(row.entry.meta.id) }) }
            }
        }
    }
}

/** TT-08 */
@Composable
private fun Notice(onDismiss: () -> Unit) {
    Card(colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.time_notice), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.time_notice_ok)) }
        }
    }
}

/** TT-03: the running timer, or the choice to start one. */
@Composable
private fun TimerCard(state: TimeState, onStart: (ActivityType, UUID?) -> Unit, onStop: () -> Unit) {
    var activity by rememberSaveable { mutableStateOf(ActivityType.INSPECTION) }
    var apiary by rememberSaveable { mutableStateOf<String?>(null) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.time_timer), style = MaterialTheme.typography.titleSmall)
            val timer = state.timer
            if (timer != null) {
                val since = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(timer.startedAt.atZone(ZoneId.systemDefault()))
                Text(stringResource(R.string.time_timer_running, since, stringResource(activityLabel(timer.activity))))
                Button(onClick = onStop, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.time_timer_stop)) }
            } else {
                DropdownField(
                    label = stringResource(R.string.time_activity),
                    options = ActivityType.entries.map { it to stringResource(activityLabel(it)) },
                    selected = activity,
                    onSelect = { activity = it },
                )
                if (state.apiaryOptions.isNotEmpty()) {
                    DropdownField(
                        label = stringResource(R.string.time_csv_apiary),
                        options = listOf<Pair<String?, String>>(null to stringResource(R.string.time_no_apiary)) + state.apiaryOptions.map { it.first.toString() to it.second },
                        selected = apiary,
                        onSelect = { apiary = it },
                    )
                }
                OutlinedButton(onClick = { onStart(activity, apiary?.let(UUID::fromString)) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.time_timer_start))
                }
            }
        }
    }
}

/** TT-04: month or year, forward and back, and the filter by person. */
@Composable
private fun Period(state: TimeState, viewModel: TimeViewModel) {
    val formatter = remember_monthFormatter()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !state.byYear, onClick = { viewModel.showYear(false) }, label = { Text(stringResource(R.string.time_month)) })
            FilterChip(selected = state.byYear, onClick = { viewModel.showYear(true) }, label = { Text(stringResource(R.string.time_year)) })
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = viewModel::previous) { Text("‹ " + stringResource(R.string.time_previous)) }
            Text(if (state.byYear) state.year.toString() else formatter.format(state.month), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = viewModel::next, enabled = state.canGoNext) { Text(stringResource(R.string.time_next) + " ›") }
        }
        if (state.personOptions.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.filter == PersonFilter.Mine, onClick = { viewModel.filter(PersonFilter.Mine) }, label = { Text(stringResource(R.string.time_filter_mine)) })
                FilterChip(selected = state.filter == PersonFilter.All, onClick = { viewModel.filter(PersonFilter.All) }, label = { Text(stringResource(R.string.time_filter_all)) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.personOptions.forEach { (id, name) ->
                    FilterChip(selected = state.filter == PersonFilter.One(id), onClick = { viewModel.filter(PersonFilter.One(id)) }, label = { Text(name) })
                }
            }
        }
    }
}

@Composable
private fun remember_monthFormatter(): DateTimeFormatter = androidx.compose.runtime.remember { DateTimeFormatter.ofPattern("LLLL yyyy") }

/** TT-05 */
@Composable
private fun Totals(state: TimeState) {
    val totals = state.totals
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.time_total, durationText(totals.minutes)), style = MaterialTheme.typography.titleSmall)
            if (totals.minutes > 0) {
                Text(stringResource(R.string.time_by_activity), style = MaterialTheme.typography.labelMedium)
                totals.byActivity.forEach { (activity, minutes) -> Text(stringResource(activityLabel(activity)) + ": " + durationText(minutes)) }
                val apiaries = state.apiaryOptions.associate { it.first to it.second }
                Text(stringResource(R.string.time_by_apiary), style = MaterialTheme.typography.labelMedium)
                totals.byApiary.forEach { (apiary, minutes) -> Text((apiary?.let(apiaries::get) ?: stringResource(R.string.time_no_apiary)) + ": " + durationText(minutes)) }
                if (totals.byPerson.size > 1) {
                    Text(stringResource(R.string.time_by_person), style = MaterialTheme.typography.labelMedium)
                    val names = state.rows.associate { it.entry.personId to it.personName }
                    totals.byPerson.forEach { (person, minutes) -> Text((names[person] ?: stringResource(R.string.time_unknown_person)) + ": " + durationText(minutes)) }
                }
            }
        }
    }
}

@Composable
private fun EntryRow(row: TimeRow, showPerson: Boolean, onClick: () -> Unit) {
    val dates = rememberDateFormatter()
    val entry = row.entry
    ListItem(
        overlineContent = { Text(dates.format(entry.date)) },
        headlineContent = { Text(durationText(entry.durationMinutes) + " · " + stringResource(activityLabel(entry.activity))) },
        supportingContent = {
            val parts = listOfNotNull(row.subject, row.personName.takeIf { showPerson }, entry.notes)
            if (parts.isNotEmpty()) Text(parts.joinToString(" · "))
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}

private fun shareCsv(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.time", file)
    val send = Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, null))
}
