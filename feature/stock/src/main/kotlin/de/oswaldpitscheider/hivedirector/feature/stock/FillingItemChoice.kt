package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import java.util.UUID

/**
 * ST-06: the choice of the jar, lid and label item of a filling. It shows nothing while the operation has no stock
 * items, so a beekeeper who does not keep a stock sees no change in the filling form. [isNew] offers the items of the
 * last filling once.
 */
@Composable
fun FillingItemChoice(
    items: FillingStockItems,
    onChange: (FillingStockItems) -> Unit,
    isNew: Boolean,
    viewModel: FillingItemChoiceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nothingChosen = items.jarItemId == null && items.lidItemId == null && items.labelItemId == null
    if (state.names.isEmpty() && nothingChosen) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.stock_choice_title), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.stock_choice_hint), style = MaterialTheme.typography.bodySmall)
        SlotField(R.string.stock_choice_jar, state.jars, state.names, items.jarItemId) { onChange(items.copy(jarItemId = it)) }
        SlotField(R.string.stock_choice_lid, state.lids, state.names, items.lidItemId) { onChange(items.copy(lidItemId = it)) }
        SlotField(R.string.stock_choice_label, state.labels, state.names, items.labelItemId) { onChange(items.copy(labelItemId = it)) }
        val last = state.last
        if (isNew && nothingChosen && last != null) {
            OutlinedButton(onClick = { onChange(last) }) { Text(stringResource(R.string.stock_choice_use_last)) }
        }
    }
}

@Composable
private fun SlotField(label: Int, options: List<ItemOption>, names: Map<UUID, String>, selected: UUID?, onSelect: (UUID?) -> Unit) {
    val none = stringResource(R.string.stock_choice_none)
    val deleted = stringResource(R.string.stock_item_deleted)
    // A chosen item that is inactive or deleted stays visible, so saving does not drop it silently (ST-12).
    val kept = selected?.takeIf { id -> options.none { it.id == id } }?.let { id -> id to (names[id] ?: deleted) }
    val all: List<Pair<UUID?, String>> = listOf<Pair<UUID?, String>>(null to none) + listOfNotNull(kept) + options.map { it.id to it.name }
    PickerField(label = stringResource(label), options = all, selected = selected, onSelect = onSelect)
}
