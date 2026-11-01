package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * Start screen of the Hives tab. Adding sits in the top bar; the app's scan button takes the corner.
 * A long press selects hives for printing labels (QR-10); labels in advance start from the top of the list (QR-19).
 */
@Composable
internal fun HiveListScreen(
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    onPrintLabels: (List<UUID>) -> Unit,
    onLabelsInAdvance: () -> Unit,
    viewModel: HiveListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val selecting = selection.isNotEmpty()
    BackHandler(enabled = selecting, onBack = viewModel::clearSelection)
    Scaffold(
        topBar = {
            if (selecting) {
                AppTopBar(stringResource(R.string.hives_selected, selection.size), onBack = viewModel::clearSelection) {
                    TextButton(onClick = {
                        onPrintLabels(selection)
                        viewModel.clearSelection()
                    }) { Text(stringResource(R.string.hives_print_labels)) }
                }
            } else {
                AppTopBar(stringResource(R.string.hives_hives)) {
                    IconButton(onClick = onAdd) {
                        Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_hive_add))
                    }
                }
            }
        },
    ) { padding ->
        StateContent(
            state = state,
            modifier = Modifier.padding(padding),
            empty = {
                LazyColumn {
                    item { AdvanceItem(onLabelsInAdvance) }
                    item { EmptyMessage(stringResource(R.string.hives_hives_empty)) }
                }
            },
        ) { hives ->
            LazyColumn {
                if (!selecting) item { AdvanceItem(onLabelsInAdvance) }
                items(hives, key = { it.id }) { hive ->
                    val selected = hive.id in selection
                    ListItem(
                        leadingContent = if (selecting) {
                            { Checkbox(checked = selected, onCheckedChange = { viewModel.toggleSelection(hive.id) }) }
                        } else {
                            null
                        },
                        headlineContent = { Text(listOfNotNull(hive.displayName, hive.number).joinToString(" · ")) },
                        supportingContent = { Text(hive.subtitle()) },
                        modifier = Modifier.combinedClickable(
                            onClickLabel = null,
                            onLongClickLabel = stringResource(R.string.hives_select_for_labels),
                            onLongClick = { viewModel.toggleSelection(hive.id) },
                            onClick = { if (selecting) viewModel.toggleSelection(hive.id) else onOpen(hive.id) },
                        ),
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/** QR-19: labels for hives not recorded yet. */
@Composable
private fun AdvanceItem(onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(R.string.hives_labels_in_advance)) },
        supportingContent = { Text(stringResource(R.string.hives_labels_in_advance_hint)) },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}

@Composable
private fun HiveListItem.subtitle(): String {
    return listOfNotNull(
        colonyName ?: stringResource(R.string.hives_hive_is_empty),
        stringResource(R.string.hives_status_retired).takeIf { retired },
        stringResource(R.string.hives_number_shared_short).takeIf { sharedNumber },
    ).joinToString(" · ")
}
