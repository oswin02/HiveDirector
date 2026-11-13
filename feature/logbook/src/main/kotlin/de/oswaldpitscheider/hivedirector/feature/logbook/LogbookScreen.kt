package de.oswaldpitscheider.hivedirector.feature.logbook

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.share.CacheFileSharing
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.PersonFilter
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.io.File
import java.util.UUID

/** The trips of a year with totals, filters and the export (VL-06, VL-08, VL-09). */
@Composable
internal fun LogbookScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    onVehicles: () -> Unit,
    viewModel: LogbookViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // VL-08: the finished file goes to the share sheet, once; a failure says so.
    LaunchedEffect(state.shareAddress) {
        state.shareAddress?.let { path ->
            shareFile(context, File(path))
            viewModel.shared()
        }
    }
    LaunchedEffect(state.exportFailed) {
        if (state.exportFailed) {
            Toast.makeText(context, R.string.logbook_export_failed, Toast.LENGTH_LONG).show()
            viewModel.shared()
        }
    }
    ReadableScaffold(
        topBar = {
            AppTopBar(
                stringResource(R.string.logbook_title),
                onBack = onBack,
                actions = { ExportMenu(viewModel::export) },
            )
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // VL-09
            item { OwnRecordNote() }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = onAdd, enabled = state.hasVehicles, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.logbook_add)) }
                    if (!state.hasVehicles) Text(stringResource(R.string.logbook_no_vehicles), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onVehicles) { Text(stringResource(R.string.logbook_vehicles)) }
                }
            }
            item { YearBar(state, viewModel) }
            item { Filters(state, viewModel) }
            item { Totals(state) }
            if (state.rows.isEmpty()) {
                item { Text(stringResource(R.string.logbook_empty), style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(state.rows, key = { it.trip.meta.id }) { row ->
                    TripItem(row, showPerson = state.personOptions.isNotEmpty(), onClick = { onOpen(row.trip.meta.id) })
                }
            }
        }
    }
}

/** VL-08: one Export button, as in the other areas, that asks for the format. */
@Composable
private fun ExportMenu(onExport: (TripFormat) -> Unit) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }) { Text(stringResource(R.string.logbook_export)) }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(text = { Text(stringResource(R.string.logbook_csv)) }, onClick = { open = false; onExport(TripFormat.CSV) })
        DropdownMenuItem(text = { Text(stringResource(R.string.logbook_pdf)) }, onClick = { open = false; onExport(TripFormat.PDF) })
    }
}

/** VL-09: the logbook is the operation's own record and claims no formal status. */
@Composable
internal fun OwnRecordNote() {
    Text(stringResource(R.string.logbook_disclaimer), style = MaterialTheme.typography.bodySmall)
}

/** VL-06: year forward and back. */
@Composable
private fun YearBar(state: LogbookState, viewModel: LogbookViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        TextButton(onClick = viewModel::previous) { Text("‹ " + stringResource(R.string.logbook_previous)) }
        Text(state.year.toString(), style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = viewModel::next, enabled = state.canGoNext) { Text(stringResource(R.string.logbook_next) + " ›") }
    }
}

/** VL-06: the filter by vehicle, and by person where there are several. */
@Composable
private fun Filters(state: LogbookState, viewModel: LogbookViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.vehicleOptions.size > 1) {
            Text(stringResource(R.string.logbook_filter_vehicle), style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.vehicleFilter == null, onClick = { viewModel.filterVehicle(null) }, label = { Text(stringResource(R.string.logbook_all)) })
                state.vehicleOptions.forEach { (id, name) ->
                    FilterChip(selected = state.vehicleFilter == id, onClick = { viewModel.filterVehicle(id) }, label = { Text(name) })
                }
            }
        }
        if (state.personOptions.isNotEmpty()) {
            Text(stringResource(R.string.logbook_filter_person), style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.personFilter == PersonFilter.Mine, onClick = { viewModel.filter(PersonFilter.Mine) }, label = { Text(stringResource(R.string.logbook_filter_mine)) })
                FilterChip(selected = state.personFilter == PersonFilter.All, onClick = { viewModel.filter(PersonFilter.All) }, label = { Text(stringResource(R.string.logbook_all)) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.personOptions.forEach { (id, name) ->
                    FilterChip(selected = state.personFilter == PersonFilter.One(id), onClick = { viewModel.filter(PersonFilter.One(id)) }, label = { Text(name) })
                }
            }
        }
    }
}

/** VL-06: the totals per vehicle, and per person where there are several. */
@Composable
private fun Totals(state: LogbookState) {
    val totals = state.totals
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.logbook_total, totals.km), style = MaterialTheme.typography.titleSmall)
            if (totals.km > 0) {
                Text(stringResource(R.string.logbook_by_vehicle), style = MaterialTheme.typography.labelMedium)
                totals.byVehicle.forEach { (id, km) ->
                    Text((state.vehicleNames[id] ?: stringResource(R.string.logbook_unknown_vehicle)) + ": " + stringResource(R.string.logbook_km, km))
                }
                if (totals.byPerson.size > 1) {
                    Text(stringResource(R.string.logbook_by_person), style = MaterialTheme.typography.labelMedium)
                    totals.byPerson.forEach { (id, km) ->
                        Text((state.personNames[id] ?: stringResource(R.string.logbook_unknown_person)) + ": " + stringResource(R.string.logbook_km, km))
                    }
                }
            }
        }
    }
}

@Composable
private fun TripItem(row: TripRow, showPerson: Boolean, onClick: () -> Unit) {
    val dates = rememberDateFormatter()
    val trip = row.trip
    ListItem(
        overlineContent = { Text(dates.format(trip.date)) },
        headlineContent = { Text(stringResource(R.string.logbook_km, trip.distanceKm) + " · " + (row.vehicleName ?: stringResource(R.string.logbook_unknown_vehicle))) },
        supportingContent = {
            val way = listOfNotNull(row.from, row.to).joinToString(" → ")
            val parts = listOfNotNull(way.takeIf { it.isNotEmpty() }, trip.purpose, row.personName.takeIf { showPerson })
            if (parts.isNotEmpty()) Text(parts.joinToString(" · "))
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}

private fun shareFile(context: Context, file: File) {
    val type = if (file.extension == "pdf") "application/pdf" else "text/csv"
    context.startActivity(CacheFileSharing.shareFile(context, "logbook", file, type))
}
