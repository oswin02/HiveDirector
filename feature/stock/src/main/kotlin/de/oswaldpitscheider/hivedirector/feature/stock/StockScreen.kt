package de.oswaldpitscheider.hivedirector.feature.stock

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.SearchField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** ST-09, ST-10: the items by kind and name with their stock; searched, filtered to the low ones. */
@Composable
internal fun StockScreen(
    onlyLow: Boolean,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    viewModel: StockListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // ST-10: the hint on the Business start page opens the list already filtered.
    LaunchedEffect(onlyLow) { if (onlyLow) viewModel.setOnlyLow(true) }
    ReadableScaffold(
        topBar = { AppTopBar(stringResource(R.string.stock_title), onBack = onBack) { AddAction(stringResource(R.string.stock_add), onClick = onAdd) } },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.any) {
                item { SearchField(state.query, viewModel::search, Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = state.onlyLow, onClick = { viewModel.setOnlyLow(!state.onlyLow) }, label = { Text(stringResource(R.string.stock_only_low)) })
                        FilterChip(selected = state.showInactive, onClick = { viewModel.setShowInactive(!state.showInactive) }, label = { Text(stringResource(R.string.stock_show_inactive)) })
                    }
                }
            }
            when {
                !state.any -> item { EmptyMessage(stringResource(R.string.stock_empty)) }
                state.rows.isEmpty() -> item { EmptyMessage(stringResource(R.string.stock_no_match)) }
            }
            // By kind: a heading before the first row of each kind.
            var previous: StockKind? = null
            state.rows.forEach { row ->
                if (row.kind != previous) {
                    previous = row.kind
                    item(key = "kind-${row.kind}") {
                        Text(stringResource(row.kind.labelRes()), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    }
                }
                item(key = row.id) { StockRowItem(row, onOpen) }
            }
        }
    }
}

@Composable
private fun StockRowItem(row: StockRow, onOpen: (UUID) -> Unit) {
    Column(Modifier.clickable { onOpen(row.id) }) {
        ListItem(
            headlineContent = { Text(row.name) },
            supportingContent = {
                val parts = listOfNotNull(
                    row.place?.let { stringResource(R.string.stock_place, it) },
                    stringResource(R.string.stock_low).takeIf { row.low },
                    stringResource(R.string.stock_inactive).takeIf { !row.active },
                )
                if (parts.isNotEmpty()) Text(parts.joinToString(" · "))
            },
            trailingContent = {
                Text(
                    levelText(row.levelMilli, row.unit),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (row.negative || row.low) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            },
        )
        HorizontalDivider()
    }
}
