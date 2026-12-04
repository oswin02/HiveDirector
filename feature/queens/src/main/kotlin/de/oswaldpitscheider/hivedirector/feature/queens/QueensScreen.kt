package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.QueenBadge
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** QN-01 to QN-03: the queens with badge, number, line, status and the colony each heads; "+" adds one (LF-12). */
@Composable
internal fun QueensScreen(onBack: () -> Unit, onAdd: () -> Unit, onOpen: (UUID) -> Unit, viewModel: QueenListViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = { AppTopBar(stringResource(R.string.queens_title), onBack = onBack) { AddAction(stringResource(R.string.queens_add), onClick = onAdd) } },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(vertical = 8.dp)) {
            item { SwitchRow(stringResource(R.string.queens_show_all), state.showAll, viewModel::showAll, Modifier.padding(horizontal = 16.dp)) }
            if (state.rows.isEmpty()) item { EmptyMessage(stringResource(R.string.queens_empty), Modifier.padding(16.dp)) }
            items(state.rows, key = { it.id }) { row ->
                Column(Modifier.clickable { onOpen(row.id) }) {
                    ListItem(
                        leadingContent = { QueenBadge(row.year) },
                        headlineContent = { Text(queenName(row.year, row.number)) },
                        supportingContent = {
                            val parts = listOfNotNull(
                                row.line,
                                row.colonyName?.let { stringResource(R.string.queens_heads, it) },
                                stringResource(row.status.label()).takeIf { row.status != QueenStatus.ACTIVE },
                            )
                            if (parts.isNotEmpty()) Text(parts.joinToString(" · "))
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
