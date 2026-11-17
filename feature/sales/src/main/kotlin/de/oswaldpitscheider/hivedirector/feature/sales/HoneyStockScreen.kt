package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.format.formatMilli
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** SA-09: the honey stock per batch and the totals per honey type and jar size. */
@Composable
internal fun HoneyStockScreen(onBack: () -> Unit, onOpenBatch: (UUID) -> Unit, viewModel: HoneyStockViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.honey_stock_title), onBack = onBack) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.rows.isEmpty()) item { EmptyMessage(stringResource(R.string.honey_stock_empty)) }
            if (state.rows.isNotEmpty()) {
                item { Text(stringResource(R.string.honey_stock_totals), style = MaterialTheme.typography.titleMedium) }
                val types = (state.totals.looseGramsByType.keys + state.totals.jarsByType.keys).toList()
                items(types) { type ->
                    ListItem(
                        headlineContent = { Text(type ?: stringResource(R.string.honey_stock_no_type)) },
                        supportingContent = { Text(stockLine(state.totals.looseGramsByType[type] ?: 0, state.totals.jarsByType[type].orEmpty(), 0)) },
                    )
                }
                item { HorizontalDivider() }
                item { Text(stringResource(R.string.honey_stock_batches), style = MaterialTheme.typography.titleMedium) }
            }
            items(state.rows, key = { it.batch.meta.id }) { row ->
                Column(Modifier.clickable { onOpenBatch(row.batch.meta.id) }) {
                    ListItem(
                        headlineContent = { Text(row.batch.code + (row.batch.honeyType?.let { " · $it" } ?: "")) },
                        supportingContent = {
                            Column {
                                Text(stockLine(row.looseGrams, row.jars, row.unknownSizeJars))
                                StockExplanation(row)
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/** The loose kilograms and the jars per size on one line. */
@Composable
internal fun stockLine(looseGrams: Long, jars: Map<Int, Int>, unknownSizeJars: Int): String {
    val parts = buildList {
        if (looseGrams != 0L) add(stringResource(R.string.sales_kilograms_value, formatMilli(looseGrams.toInt())) + " " + stringResource(R.string.honey_stock_loose))
        jars.toSortedMap(compareByDescending { it }).forEach { (size, n) -> add(pluralStringResource(R.plurals.honey_stock_jars_of_size, n, n, size)) }
        if (unknownSizeJars != 0) add(pluralStringResource(R.plurals.honey_stock_jars_unknown, unknownSizeJars, unknownSizeJars))
    }
    return parts.joinToString(" · ").ifEmpty { stringResource(R.string.honey_stock_none) }
}

internal fun BatchStock.isEmpty() = !hasStock && unknownSizeJars == 0
