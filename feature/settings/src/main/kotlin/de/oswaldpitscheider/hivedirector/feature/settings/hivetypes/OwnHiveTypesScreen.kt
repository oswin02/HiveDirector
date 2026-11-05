package de.oswaldpitscheider.hivedirector.feature.settings.hivetypes

import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.ui.component.nameRes
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.settings.R
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** The own hive types of the operation: add, rename, delete while no hive has them (HT-04 to HT-06). */
@Composable
internal fun OwnHiveTypesScreen(onBack: () -> Unit, viewModel: OwnHiveTypesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.settings_own_hive_types), onBack = onBack) {
                IconButton(onClick = viewModel::startAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.settings_own_hive_types_add))
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding)) {
            item {
                Text(
                    stringResource(R.string.settings_hive_types_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            if (state.types.isEmpty()) item { EmptyMessage(stringResource(R.string.settings_own_hive_types_empty)) }
            items(state.types, key = { it.id }) { row ->
                ListItem(
                    leadingContent = { ColourDot(row.colour) },
                    headlineContent = { Text(row.name) },
                    supportingContent = { Text(pluralStringResource(R.plurals.settings_own_hive_types_hives, row.hives, row.hives)) },
                    modifier = Modifier.clickable { viewModel.startEdit(row.id) },
                )
                HorizontalDivider()
            }
        }
    }
    state.form?.let { form -> OwnTypeDialog(form, viewModel) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnTypeDialog(form: OwnTypeForm, viewModel: OwnHiveTypesViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::cancel,
        title = { Text(stringResource(if (form.id == null) R.string.settings_own_hive_types_new else R.string.settings_own_hive_types_edit)) },
        text = {
            Column {
                FormTextField(
                    label = stringResource(R.string.settings_own_hive_types_name),
                    value = form.name,
                    onValueChange = viewModel::edit,
                    error = form.error?.let { errorText(it) },
                    maxLength = OwnHiveType.NAME_MAX_LENGTH,
                )
                // HT-10: the label colour from the palette.
                Text(stringResource(R.string.settings_own_hive_types_colour), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    LabelColour.entries.forEach { colour ->
                        ColourDot(
                            colour,
                            selected = colour == form.colour,
                            modifier = Modifier.selectable(selected = colour == form.colour, onClick = { viewModel.pickColour(colour) }),
                        )
                    }
                }
                if (form.id != null) {
                    TextButton(onClick = viewModel::requestDelete) { Text(stringResource(UiR.string.core_ui_delete)) }
                }
                form.inUseBy?.let { hives ->
                    Text(
                        pluralStringResource(R.plurals.settings_own_hive_types_in_use, hives, hives),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = viewModel::save) { Text(stringResource(UiR.string.core_ui_save)) } },
        dismissButton = { TextButton(onClick = viewModel::cancel) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
    if (form.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.settings_own_hive_types_delete_title),
            text = stringResource(R.string.settings_own_hive_types_delete_text),
            onConfirm = viewModel::delete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

/** HT-10: a palette colour; a ring marks the picked one. */
@Composable
private fun ColourDot(colour: LabelColour, modifier: Modifier = Modifier, selected: Boolean = false) {
    val name = stringResource(colour.nameRes())
    Box(
        modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0xFF000000 or colour.rgb.toLong()))
            .border(if (selected) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
            .semantics { contentDescription = name },
    )
}

@Composable
private fun errorText(error: ValidationError): String = when (error) {
    ValidationError.NAME_TOO_LONG -> stringResource(R.string.settings_own_hive_types_error_too_long)
    ValidationError.OWN_TYPE_NAME_TAKEN -> stringResource(R.string.settings_own_hive_types_error_taken)
    else -> stringResource(R.string.settings_own_hive_types_error_missing)
}
