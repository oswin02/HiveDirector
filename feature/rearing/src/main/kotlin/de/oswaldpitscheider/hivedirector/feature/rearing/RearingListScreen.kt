package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** RS-03: the rearing series, newest day of grafting first, filtered by year; "+" adds one. */
@Composable
internal fun RearingListScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    viewModel: RearingListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.rearing_title), onBack = onBack) { AddAction(stringResource(R.string.rearing_add), onAdd) }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(Modifier.padding(padding)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                DropdownField(
                    label = stringResource(R.string.rearing_filter_year),
                    options = listOf<Pair<Int?, String>>(null to stringResource(R.string.rearing_all_years)) + state.years.map { it to it.toString() },
                    selected = state.year,
                    onSelect = viewModel::setYear,
                )
            }
            val year = state.year
            state.totals?.let { if (year != null) Totals(year, it) }
            if (state.rows.isEmpty()) EmptyMessage(stringResource(R.string.rearing_none))
            LazyColumn {
                items(state.rows, key = { it.id }) { row ->
                    ListItem(
                        headlineContent = { Text(row.name) },
                        supportingContent = { RowDetails(row) },
                        modifier = Modifier.clickable { onOpen(row.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/** RS-13: the totals of the chosen year, below the filter. */
@Composable
private fun Totals(year: Int, totals: SeriesTotals) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(stringResource(R.string.rearing_totals, year), style = MaterialTheme.typography.titleMedium)
        Text(countsText(totals.counts), style = MaterialTheme.typography.bodyMedium)
        ratesText(totals.acceptanceRate, totals.successRate)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
    HorizontalDivider()
}

@Composable
private fun RowDetails(row: SeriesSummary) {
    val dates = rememberDateFormatter()
    val value = R.string.rearing_row_value
    Column {
        Text(stringResource(R.string.rearing_row_graft, dates.format(row.graftDate)))
        row.breeder?.let { Text(stringResource(value, stringResource(R.string.rearing_breeder), breederText(it))) }
        row.starter?.let { Text(stringResource(value, stringResource(R.string.rearing_starter), seriesColonyText(it))) }
        row.finisher?.let { Text(stringResource(value, stringResource(R.string.rearing_finisher), seriesColonyText(it))) }
        if (row.counts.isNotEmpty()) Text(countsText(row.counts))
        ratesText(row.acceptanceRate, row.successRate)?.let { Text(it) }
        row.cancelled?.let { Text(stringResource(R.string.rearing_called_off, dates.format(it))) }
    }
}
