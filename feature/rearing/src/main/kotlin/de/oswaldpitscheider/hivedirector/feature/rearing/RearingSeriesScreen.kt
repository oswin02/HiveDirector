package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.ui.component.ShowAllButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** RS-04, RS-08: a series with its data, its tasks, its counts and its mating nucs; editing is the pencil in the top bar (LF-13). */
@Composable
internal fun RearingSeriesScreen(
    id: UUID,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onOpenColony: (UUID) -> Unit,
    onOpenQueen: (UUID) -> Unit,
    onOpenTask: (UUID) -> Unit,
    onAddNucs: () -> Unit,
    onOpenNuc: (UUID) -> Unit,
    onOpenHive: (UUID) -> Unit,
    onOpenStation: (UUID) -> Unit,
    viewModel: RearingSeriesViewModel = hiltViewModel<RearingSeriesViewModel, RearingSeriesViewModel.Factory>(
        key = "rearing/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val page = state.page
    ReadableScaffold(
        topBar = {
            AppTopBar(page?.series?.name.orEmpty(), onBack = onClose) {
                IconButton(onClick = onEdit) { Icon(painterResource(UiR.drawable.ic_edit), contentDescription = stringResource(UiR.string.core_ui_edit)) }
            }
        },
    ) { padding ->
        if (page == null) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Facts(page, onOpenColony, onOpenQueen)
            SeriesHints(page.hints, onForm = false)
            StationNoticeText(page.stationNotice, onForm = false)
            page.station?.let { StationSection(it, onOpenStation) }
            TaskSection(page.tasks, onOpenTask)
            CountSection(page.series)
            QueenSection(page.queens, onCreate = viewModel::requestQueens)
            NucSection(page, onAddNucs, onOpenNuc, onOpenHive, onShowAll = viewModel::showAllNucs)
            page.fee?.let { StationFeeFact(it) }
            if (page.series.cancelled == null) {
                OutlinedButton(onClick = viewModel::requestCancel, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text(stringResource(R.string.rearing_call_off))
                }
            }
        }
    }
    state.creating?.let { QueenDialog(it, onChange = viewModel::updateQueenCount, onConfirm = viewModel::confirmQueens, onDismiss = viewModel::dismissQueens) }
    state.cancelling?.let { date ->
        CancelDialog(date, state.today, onPick = viewModel::pickCancelDate, onConfirm = viewModel::confirmCancel, onDismiss = viewModel::dismissCancel)
    }
}

@Composable
private fun Facts(page: SeriesPage, onOpenColony: (UUID) -> Unit, onOpenQueen: (UUID) -> Unit) {
    val dates = rememberDateFormatter()
    val series = page.series
    FactItem(stringResource(R.string.rearing_graft_date), dates.format(series.graftDate))
    FactItem(stringResource(R.string.rearing_fact_day), dayText(page.day))
    series.breeder?.let { breeder ->
        FactItem(
            stringResource(R.string.rearing_breeder),
            breederText(breeder),
            onClick = (breeder as? Breeder.Own)?.let { own -> { onOpenQueen(own.id) } },
        )
    }
    ColonyFact(stringResource(R.string.rearing_starter), series.starter, onOpenColony)
    ColonyFact(stringResource(R.string.rearing_finisher), series.finisher, onOpenColony)
    series.cancelled?.let { Text(stringResource(R.string.rearing_called_off, dates.format(it)), style = MaterialTheme.typography.bodyLarge) }
    page.notes?.let { FactItem(stringResource(R.string.rearing_notes), it) }
}

/** RS-27: the mating station with the copied drone colony, its opening times and rules; a deleted one keeps the copies (RS-26). */
@Composable
private fun StationSection(station: SeriesStation, onOpen: (UUID) -> Unit) {
    val record = station.record
    Section(stringResource(R.string.rearing_station))
    FactItem(
        stringResource(R.string.rearing_station),
        if (record == null) stringResource(R.string.rearing_station_deleted, station.name) else station.name,
        onClick = record?.let { { onOpen(station.id) } },
    )
    station.droneColony?.let { FactItem(stringResource(R.string.rearing_station_drone_colony), it) }
    if (record == null) return
    OpeningTimes(record)
    record.notes?.let { FactItem(stringResource(R.string.rearing_station_rules), it) }
}

/** RS-31: the fee of the station times the number of mating nucs; nothing is booked. */
@Composable
private fun StationFeeFact(fee: StationFee) {
    FactItem(
        stringResource(R.string.rearing_station_total_fee),
        stringResource(R.string.rearing_station_total_fee_value, fee.nucs, formatEuro(fee.feeCents.toLong()), formatEuro(fee.totalCents)),
    )
}

/** RS-04: "day +5"; "in 9 days" before the day of grafting. */
@Composable
private fun dayText(day: Long): String = when {
    day > 0 -> stringResource(R.string.rearing_day_after, day.toInt())
    day == 0L -> stringResource(R.string.rearing_day_zero)
    else -> abs(day).toInt().let { pluralStringResource(R.plurals.rearing_day_before, it, it) }
}

@Composable
private fun ColonyFact(label: String, colony: SeriesColony?, onOpen: (UUID) -> Unit) {
    if (colony == null) return
    FactItem(
        label,
        seriesColonyText(colony),
        onClick = if (colony.deleted) null else ({ onOpen(colony.id) }),
        icon = UiR.drawable.ic_hive,
    )
}

/** RS-04: the tasks by date with done and open; a tap opens the task, where it is changed or deleted (RS-07). */
@Composable
private fun TaskSection(tasks: List<SeriesTask>, onOpen: (UUID) -> Unit) {
    val dates = rememberDateFormatter()
    Section(stringResource(R.string.rearing_tasks))
    if (tasks.isEmpty()) Text(stringResource(R.string.rearing_tasks_none), style = MaterialTheme.typography.bodyMedium)
    tasks.forEach { task ->
        val parts = listOfNotNull(
            dates.format(task.date),
            stringResource(if (task.done) R.string.rearing_task_done else R.string.rearing_task_open),
            task.colony?.let { seriesColonyText(it) },
        )
        ListItem(
            headlineContent = { Text(task.title) },
            supportingContent = { Text(parts.joinToString(" · ")) },
            modifier = Modifier.clickable { onOpen(task.id) },
        )
        HorizontalDivider()
    }
}

@Composable
private fun CountSection(series: SeriesSummary) {
    Section(stringResource(R.string.rearing_counts))
    if (series.counts.isEmpty()) Text(stringResource(R.string.rearing_counts_none), style = MaterialTheme.typography.bodyMedium)
    series.counts.forEach { (kind, count) -> FactItem(stringResource(kind.label()), count.toString()) }
    series.acceptanceRate?.let { FactItem(stringResource(R.string.rearing_rate_acceptance), stringResource(R.string.rearing_percent, it)) }
    series.successRate?.let { FactItem(stringResource(R.string.rearing_rate_success), stringResource(R.string.rearing_percent, it)) }
}

/** RS-17: the queens made from the series and "Create queens", while some of those hatched are left. */
@Composable
private fun QueenSection(queens: SeriesQueens, onCreate: () -> Unit) {
    Section(stringResource(R.string.rearing_queens))
    FactItem(stringResource(R.string.rearing_queens_made), queens.made.toString())
    if (queens.left == 0) {
        Text(stringResource(R.string.rearing_queens_none_left), style = MaterialTheme.typography.bodyMedium)
    } else {
        OutlinedButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rearing_queens_create)) }
    }
}

/** RS-17: asks for the number of queens. */
@Composable
private fun QueenDialog(typed: QueenCount, onChange: (String) -> Unit, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rearing_queens_create)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.rearing_queens_create_text))
                FormTextField(
                    label = stringResource(R.string.rearing_queens_count),
                    value = typed.count,
                    onValueChange = onChange,
                    error = typed.error?.let { stringResource(it.message()) },
                    wholeNumber = true,
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.rearing_queens_create_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}

/** RS-04, RS-14: the mating nucs; a tap changes one, the symbol opens its hive. */
@Composable
private fun NucSection(page: SeriesPage, onAdd: () -> Unit, onOpen: (UUID) -> Unit, onOpenHive: (UUID) -> Unit, onShowAll: () -> Unit) {
    val dates = rememberDateFormatter()
    Section(stringResource(R.string.rearing_nucs))
    if (page.nucs.isEmpty()) Text(stringResource(R.string.rearing_nucs_none), style = MaterialTheme.typography.bodyMedium)
    page.nucs.forEach { nuc ->
        val parts = listOfNotNull(
            stringResource(nuc.outcome.label()),
            nuc.givenDate?.let { stringResource(R.string.rearing_nuc_given_on, dates.format(it)) },
        )
        val hive = nuc.name as? NucName.InHive
        ListItem(
            headlineContent = { Text(nucText(nuc.name)) },
            supportingContent = { Text(parts.joinToString(" · ")) },
            trailingContent = hive?.let {
                {
                    IconButton(onClick = { onOpenHive(it.hiveId) }) {
                        Icon(painterResource(UiR.drawable.ic_hive), contentDescription = stringResource(R.string.rearing_nuc_open_hive, it.name))
                    }
                }
            },
            modifier = Modifier.clickable { onOpen(nuc.id) },
        )
        HorizontalDivider()
    }
    if (page.moreNucs) ShowAllButton(onShowAll)
    OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rearing_nucs_add)) }
}

/** RS-08: the confirmation with the date the series is called off on. */
@Composable
private fun CancelDialog(date: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rearing_call_off)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.rearing_call_off_text))
                DateField(label = stringResource(R.string.rearing_call_off_date), date = date, error = null, onPick = onPick, latest = today)
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.rearing_call_off)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}
