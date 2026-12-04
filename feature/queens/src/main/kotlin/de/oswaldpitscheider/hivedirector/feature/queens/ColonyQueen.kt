package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.QueenBadge
import java.util.UUID

/**
 * QN-11, QN-16: the queen section of the colony detail, put there by `:app`: the current queen with her colour,
 * "Add queen" for a new one and "Change queen" for one of the operation, and the earlier queens with their dates.
 */
@Composable
fun ColonyQueen(
    colonyId: UUID,
    onOpenQueen: (UUID) -> Unit,
    onAddQueen: () -> Unit,
    onChangeQueen: () -> Unit,
    viewModel: ColonyQueenViewModel = hiltViewModel<ColonyQueenViewModel, ColonyQueenViewModel.Factory>(
        key = "colony-queen/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) return
    Column {
        SectionTitle(stringResource(R.string.queens_section))
        val current = state.current
        if (current == null) {
            Text(stringResource(R.string.queens_section_none), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
        } else {
            QueenRowItem(current, onOpenQueen)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAddQueen, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.queens_add_to_colony)) }
            OutlinedButton(onClick = onChangeQueen, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.queens_change)) }
        }
        val earlier = state.history.filter { it.to != null }
        if (earlier.isNotEmpty()) {
            Text(stringResource(R.string.queens_history), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            earlier.forEach { QueenRowItem(it, onOpenQueen) }
        }
    }
}

@Composable
private fun QueenRowItem(row: ColonyQueenRow, onOpen: (UUID) -> Unit) {
    ListItem(
        leadingContent = { QueenBadge(row.year) },
        headlineContent = { Text(queenName(row.year, row.number)) },
        supportingContent = {
            val colour = row.colour?.let { stringResource(it.label()) }
            Text(listOfNotNull(row.line, colour, period(row.from, row.to)).joinToString(" · "))
        },
        modifier = Modifier.clickable { onOpen(row.queenId) },
    )
    HorizontalDivider()
}
