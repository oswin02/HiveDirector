package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.book.QualityBookAction
import de.oswaldpitscheider.hivedirector.feature.harvest.kilograms
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Harvest batches, newest first, with their totals (HV-06). Reached from the More tab. */
@Composable
internal fun BatchListScreen(
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    /** HV-14: starts the scan mode for removals. */
    onNotExtracted: () -> Unit,
    onContainers: () -> Unit,
    /** HQ-13: the cleaning log. */
    onCleanings: () -> Unit,
    onScanRemovals: () -> Unit,
    onBack: () -> Unit,
    viewModel: BatchListViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // HQ-11: the operation book of a year.
    var bookOpen by remember { mutableStateOf(false) }
    QualityBookAction(open = bookOpen, onOpened = { bookOpen = false })
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.harvest_title), onBack = onBack) {
                IconButton(onClick = onScanRemovals) {
                    Icon(painterResource(UiR.drawable.ic_qr_code_scanner), stringResource(R.string.harvest_scan_removals))
                }
                AddAction(stringResource(R.string.harvest_batch_add), onAdd)
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val dates = rememberDateFormatter()
        LazyColumn(Modifier.padding(padding)) {
            // HV-15, HV-21: the removals waiting for an extraction come first.
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.harvest_not_extracted)) },
                    supportingContent = { Text(pluralStringResource(R.plurals.harvest_not_extracted_count, state.notExtracted, state.notExtracted)) },
                    modifier = Modifier.clickable(onClick = onNotExtracted),
                )
                HorizontalDivider()
            }
            item {
                ListItem(headlineContent = { Text(stringResource(R.string.harvest_containers)) }, modifier = Modifier.clickable(onClick = onContainers))
                HorizontalDivider()
            }
            item {
                ListItem(headlineContent = { Text(stringResource(R.string.harvest_cleanings)) }, modifier = Modifier.clickable(onClick = onCleanings))
                HorizontalDivider()
            }
            item {
                ListItem(headlineContent = { Text(stringResource(R.string.harvest_book_menu)) }, modifier = Modifier.clickable { bookOpen = true })
                HorizontalDivider()
            }
            if (state.rows.isEmpty()) item { EmptyMessage(stringResource(R.string.harvest_batches_empty)) }
            items(state.rows, key = { it.id }) { row ->
                ListItem(
                    headlineContent = { Text(row.code) },
                    supportingContent = {
                        Text(
                            listOfNotNull(
                                dates.format(row.date),
                                stringResource(R.string.harvest_quality_analysis_missing).takeIf { row.analysisMissing },
                                stringResource(R.string.harvest_quality_heated).takeIf { row.heatedTooHigh },
                                stringResource(R.string.harvest_quality_stored).takeIf { row.storedTooLong },
                            ).joinToString(" · "),
                        )
                    },
                    trailingContent = { Text(kilograms(row.total)) },
                    modifier = Modifier.clickable { onOpen(row.id) },
                )
                HorizontalDivider()
            }
        }
    }
}
