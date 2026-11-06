package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.AlertDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.hiveTypeText
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryFilterField
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.SearchField
import de.oswaldpitscheider.hivedirector.core.ui.component.SearchableListDialog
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
    onBack: (() -> Unit)? = null,
    viewModel: HiveListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val apiaryId by viewModel.apiaryId.collectAsStateWithLifecycle()
    val apiaries by viewModel.apiaries.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val typeChoices by viewModel.typeChoices.collectAsStateWithLifecycle()
    val typeFilter by viewModel.typeFilter.collectAsStateWithLifecycle()
    val delete by viewModel.delete.collectAsStateWithLifecycle()
    val selecting = selection.isNotEmpty()
    BackHandler(enabled = selecting, onBack = viewModel::clearSelection)
    ReadableScaffold(
        topBar = {
            if (selecting) {
                AppTopBar(stringResource(R.string.hives_selected, selection.size), onBack = viewModel::clearSelection) {
                    // LF-21: deletes the selected hives after one question.
                    IconButton(onClick = viewModel::requestDelete) {
                        Icon(painterResource(UiR.drawable.ic_delete), stringResource(UiR.string.core_ui_delete))
                    }
                }
            } else {
                AppTopBar(stringResource(R.string.hives_hives), onBack) {
                    // LF-20: labels for hives not recorded yet, a symbol in the top bar.
                    IconButton(onClick = onLabelsInAdvance) {
                        Icon(painterResource(UiR.drawable.ic_print), stringResource(R.string.hives_labels_in_advance))
                    }
                    IconButton(onClick = onAdd) {
                        Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_hive_add))
                    }
                    HiveListMenu(onSelectAll = viewModel::selectAllShown)
                }
            }
        },
    ) { padding ->
        when (val dialog = delete) {
            is HiveListDelete.Confirm -> ConfirmDeleteDialog(
                title = pluralStringResource(R.plurals.hives_delete_hives_title, dialog.count, dialog.count),
                text = stringResource(R.string.hives_delete_hives_text),
                onConfirm = viewModel::confirmDelete,
                onDismiss = viewModel::dismissDelete,
            )
            is HiveListDelete.Blocked -> NoticeDialog(
                title = stringResource(R.string.hives_delete_hives_blocked_title),
                text = pluralStringResource(R.plurals.hives_delete_hives_blocked_text, dialog.occupied, dialog.occupied),
                onDismiss = viewModel::dismissDelete,
            )
            null -> Unit
        }
        Column(Modifier.padding(padding)) {
            if (selecting) {
                // LF-19: the actions for the selection stand in a bar below the top bar.
                Button(
                    onClick = {
                        onPrintLabels(selection)
                        viewModel.clearSelection()
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                ) { Text(stringResource(R.string.hives_print_labels)) }
            }
            // The search and the filters stay while selecting, so that an apiary is chosen by filtering (LO-13).
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SearchField(query, viewModel::setQuery)
                ApiaryFilterField(apiaries, apiaryId, viewModel::setApiary)
                TypeFilterField(typeChoices, typeFilter, viewModel::setTypeFilter)
            }
            StateContent(
                state = state,
                empty = {
                    LazyColumn {
                        val filtered = query.isNotBlank() || apiaryId != null || typeFilter != null
                        item { EmptyMessage(stringResource(if (filtered) UiR.string.core_ui_no_matches else R.string.hives_hives_empty)) }
                    }
                },
            ) { hives ->
                LazyColumn {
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
}

/** HT-08: limits the list to one type, or to hives without a type; "All types" shows everything. */
@Composable
private fun TypeFilterField(choices: List<HiveTypeChoice>, selected: HiveTypeChoice?, onSelect: (HiveTypeChoice?) -> Unit) {
    PickerField(
        label = stringResource(UiR.string.core_ui_hive_type),
        options = listOf<Pair<HiveTypeChoice?, String>>(null to stringResource(R.string.hives_all_types)) + choices.map { it to hiveTypeText(it) },
        selected = selected,
        onSelect = onSelect,
    )
}

@Composable
private fun HiveListItem.subtitle(): String {
    return listOfNotNull(
        colonyName ?: stringResource(R.string.hives_hive_is_empty),
        type?.let { hiveTypeText(it) },
        stringResource(R.string.hives_status_retired).takeIf { retired },
        stringResource(R.string.hives_number_shared_short).takeIf { sharedNumber },
    ).joinToString(" · ")
}

/** LF-19: the menu of the top bar; "Select all shown" selects without a long press. */
@Composable
private fun HiveListMenu(onSelectAll: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(painterResource(UiR.drawable.ic_more_vert), stringResource(UiR.string.core_ui_more_actions))
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(text = { Text(stringResource(R.string.hives_selection_all_shown)) }, onClick = { open = false; onSelectAll() })
    }
}
