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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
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
    val typeChanged by viewModel.typeChanged.collectAsStateWithLifecycle()
    val selecting = selection.isNotEmpty()
    var choosingApiary by remember { mutableStateOf(false) }
    var choosingType by remember { mutableStateOf(false) }
    BackHandler(enabled = selecting, onBack = viewModel::clearSelection)
    ReadableScaffold(
        topBar = {
            if (selecting) {
                AppTopBar(stringResource(R.string.hives_selected, selection.size), onBack = viewModel::clearSelection)
            } else {
                AppTopBar(stringResource(R.string.hives_hives), onBack) {
                    IconButton(onClick = onAdd) {
                        Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_hive_add))
                    }
                    HiveListMenu(onSelectAll = viewModel::selectAllShown)
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (selecting) {
                // LF-19: the actions for the selection stand in a bar below the top bar.
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // LO-13: all active hives of an apiary at once.
                    if (apiaries.isNotEmpty()) {
                        OutlinedButton(onClick = { choosingApiary = true }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_select_apiary)) }
                    }
                    // HT-09: a type for all selected hives at once.
                    OutlinedButton(onClick = { choosingType = true }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_set_type)) }
                    Button(
                        onClick = {
                            onPrintLabels(selection)
                            viewModel.clearSelection()
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.hives_print_labels)) }
                }
            } else {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SearchField(query, viewModel::setQuery)
                    ApiaryFilterField(apiaries, apiaryId, viewModel::setApiary)
                    TypeFilterField(typeChoices, typeFilter, viewModel::setTypeFilter)
                }
            }
            StateContent(
                state = state,
                empty = {
                    LazyColumn {
                        item { AdvanceItem(onLabelsInAdvance) }
                        val filtered = query.isNotBlank() || apiaryId != null || typeFilter != null
                        item { EmptyMessage(stringResource(if (filtered) UiR.string.core_ui_no_matches else R.string.hives_hives_empty)) }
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
    if (choosingType) {
        TypeDialog(
            choices = typeChoices,
            onPick = { choice ->
                viewModel.setTypeOfSelection(choice)
                choosingType = false
            },
            onDismiss = { choosingType = false },
        )
    }
    typeChanged?.let { count ->
        AlertDialog(
            onDismissRequest = viewModel::dismissTypeChanged,
            text = { Text(pluralStringResource(R.plurals.hives_type_changed, count, count)) },
            confirmButton = { TextButton(onClick = viewModel::dismissTypeChanged) { Text(stringResource(android.R.string.ok)) } },
        )
    }
    if (choosingApiary) {
        SearchableListDialog(
            label = stringResource(R.string.hives_select_apiary),
            options = apiaries,
            onPick = { id ->
                viewModel.selectApiary(id)
                choosingApiary = false
            },
            onDismiss = { choosingApiary = false },
        )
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

/** HT-09: the type to give the selected hives, or "No type" to remove it. */
@Composable
private fun TypeDialog(choices: List<HiveTypeChoice>, onPick: (HiveTypeChoice) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hives_set_type)) },
        text = {
            LazyColumn {
                items(choices) { choice ->
                    ListItem(headlineContent = { Text(hiveTypeText(choice)) }, modifier = Modifier.clickable { onPick(choice) })
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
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
