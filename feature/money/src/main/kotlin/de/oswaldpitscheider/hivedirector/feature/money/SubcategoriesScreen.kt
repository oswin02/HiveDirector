package de.oswaldpitscheider.hivedirector.feature.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage

/** MO-03: the own subcategories below the fixed categories; added, renamed and deleted. */
@Composable
internal fun SubcategoriesScreen(onBack: () -> Unit, viewModel: SubcategoriesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.money_subcategories_title), onBack = onBack) {
                AddAction(stringResource(R.string.money_subcategories_add), onClick = { viewModel.startAdding(null) })
            }
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.items.isEmpty()) item { EmptyMessage(stringResource(R.string.money_subcategories_empty)) }
            var previous: BookingCategory? = null
            state.items.forEach { row ->
                if (row.category != previous) {
                    previous = row.category
                    item(key = "category-${row.category}") {
                        Text(stringResource(row.category.labelRes()), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    }
                }
                item(key = row.id) {
                    Column(Modifier.clickable { viewModel.startRenaming(row.id) }) {
                        ListItem(headlineContent = { Text(row.name) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
    state.editing?.let { SubcategoryDialog(it, state.error, viewModel) }
    state.confirmingDelete?.let {
        ConfirmDeleteDialog(text = stringResource(R.string.money_subcategory_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

@Composable
private fun SubcategoryDialog(edit: SubcategoryEdit, error: de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError?, viewModel: SubcategoriesViewModel) {
    var name by remember(edit) { mutableStateOf(edit.name) }
    var category by remember(edit) { mutableStateOf(edit.category) }
    AlertDialog(
        onDismissRequest = viewModel::cancel,
        title = { Text(stringResource(if (edit.id == null) R.string.money_subcategory_new else R.string.money_subcategory_rename)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // The category of an existing subcategory does not change (MO-03).
                if (edit.id == null) {
                    DropdownField(
                        label = stringResource(R.string.money_category),
                        options = BookingCategory.entries.map { it to stringResource(it.labelRes()) },
                        selected = category,
                        onSelect = { category = it },
                        error = error?.takeIf { it == de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.CATEGORY_MISSING }?.let { stringResource(it.subcategoryMessage()) },
                    )
                }
                FormTextField(
                    label = stringResource(R.string.money_subcategory_name),
                    value = name,
                    onValueChange = { name = it },
                    error = error?.takeIf { it != de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.CATEGORY_MISSING }?.let { stringResource(it.subcategoryMessage()) },
                    maxLength = BookingSubcategory.NAME_MAX_LENGTH,
                )
            }
        },
        confirmButton = { TextButton(onClick = { viewModel.save(category, name) }) { Text(stringResource(UiR.string.core_ui_save)) } },
        dismissButton = {
            Row {
                // LF-13: a record edited in a dialog is deleted in that dialog.
                edit.id?.let { id -> TextButton(onClick = { viewModel.requestDelete(id) }) { Text(stringResource(UiR.string.core_ui_delete)) } }
                TextButton(onClick = viewModel::cancel) { Text(stringResource(UiR.string.core_ui_cancel)) }
            }
        },
    )
}
