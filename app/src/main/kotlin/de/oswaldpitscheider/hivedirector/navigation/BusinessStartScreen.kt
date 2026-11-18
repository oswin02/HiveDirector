package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.ui.res.pluralStringResource
import de.oswaldpitscheider.hivedirector.feature.stock.StockRoute
import java.time.ZoneId
import de.oswaldpitscheider.hivedirector.feature.sync.SyncRoute
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.model.sync.BusinessFolderHint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.HintRow
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold

/** Start screen of the area Business (BU-01). */
@Composable
internal fun BusinessStartRoute(onOpen: (NavKey) -> Unit, viewModel: BusinessStartViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState(initial = BusinessStartState.Open(emptyList()))
    BusinessStartScreen(state, onOpen)
}

@Composable
internal fun BusinessStartScreen(state: BusinessStartState, onOpen: (NavKey) -> Unit) {
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.nav_business)) }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            when (state) {
                is BusinessStartState.Open -> {
                    // BU-02: the note is always at the top while the gate is open.
                    Text(
                        stringResource(R.string.business_preview),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                    // BU-13, LF-25: the business records stay on this phone until the folder is connected.
                    if (state.folderMissing) {
                        HintRow(
                            stringResource(R.string.business_folder_missing),
                            action = stringResource(R.string.business_folder_connect),
                            onAction = { onOpen(SyncRoute) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    state.folderHint?.let { hint -> FolderHint(hint, onOpenSync = { onOpen(SyncRoute) }) }
                    if (state.lowStock > 0) LowStockHint(state.lowStock, onOpen = { onOpen(StockRoute(onlyLow = true)) })
                    state.entries.forEach { entry ->
                        ListItem(
                            headlineContent = { Text(stringResource(entry.title)) },
                            modifier = Modifier.clickable { onOpen(entry.route) },
                        )
                        HorizontalDivider()
                    }
                }
                BusinessStartState.Locked -> Text(
                    stringResource(R.string.business_locked),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

/** BU-15: the business folder has not synced for 14 days; the data is the state of its last sync. */
@Composable
private fun FolderHint(hint: BusinessFolderHint, onOpenSync: () -> Unit) {
    val date = rememberDateFormatter().format(hint.lastSync.atZone(ZoneId.systemDefault()).toLocalDate())
    HintRow(
        stringResource(R.string.business_folder_stale, date),
        action = stringResource(R.string.business_folder_stale_action),
        onAction = onOpenSync,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

/** ST-10: how many items are at or below their minimum, with a way to the filtered stock list; no notification. */
@Composable
private fun LowStockHint(count: Int, onOpen: () -> Unit) {
    HintRow(
        pluralStringResource(R.plurals.business_low_stock, count, count),
        action = stringResource(R.string.business_low_stock_action),
        onAction = onOpen,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

