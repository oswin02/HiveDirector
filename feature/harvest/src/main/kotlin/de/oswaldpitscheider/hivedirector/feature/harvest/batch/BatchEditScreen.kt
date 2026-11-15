package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.message
import java.util.UUID

@Composable
internal fun BatchEditScreen(
    id: UUID?,
    /** QR-45: the free container whose scan started this batch. */
    containerId: UUID?,
    /** QR-45: scans the label of a container; the container comes back through `PickedContainer`. */
    onScanContainer: () -> Unit,
    onCreated: (UUID) -> Unit,
    onClose: () -> Unit,
    viewModel: BatchEditViewModel = hiltViewModel<BatchEditViewModel, BatchEditViewModel.Factory>(
        key = "batch/$id/$containerId",
        creationCallback = { it.create(id, containerId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.created) { state.created?.let(onCreated) }
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.harvest_batch_new else R.string.harvest_batch_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val update = viewModel::update
        val messages = state.errors.mapValues { stringResource(it.value.message()) }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                FormTextField(
                    label = stringResource(R.string.harvest_batch_code),
                    value = form.code,
                    onValueChange = { update(form.copy(code = it)) },
                    error = messages[BatchField.CODE],
                )
                Text(
                    stringResource(R.string.harvest_batch_code_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // HV-11: the extraction is not in the future.
            DateField(
                label = stringResource(R.string.harvest_batch_date),
                date = form.date,
                latest = state.today,
                error = messages[BatchField.DATE],
                onPick = { update(form.copy(date = it)) },
            )
            // HV-26: the container is not required; QR-45: a scan picks it.
            Column {
                PickerField(
                    label = stringResource(R.string.harvest_batch_container),
                    options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.harvest_batch_container_none)) + state.containers.map { it.meta.id as UUID? to it.name },
                    selected = form.containerId,
                    onSelect = { update(form.copy(containerId = it)) },
                )
                if (state.isNew) {
                    OutlinedButton(onClick = onScanContainer, modifier = Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.harvest_batch_container_scan)) }
                }
            }
            // HQ-01: the kind of honey decides some limits, the switch asks for those of the Pflichtenheft.
            PickerField(
                label = stringResource(R.string.harvest_quality_class),
                options = listOf<Pair<QualityClass?, String>>(null to stringResource(R.string.harvest_quality_class_none)) +
                    QualityClass.entries.map { it as QualityClass? to qualityClassLabel(it) },
                selected = form.qualityClass,
                onSelect = { update(form.copy(qualityClass = it)) },
            )
            Column {
                SwitchRow(
                    label = stringResource(R.string.harvest_quality_mark),
                    checked = form.qualityMark,
                    onCheckedChange = { update(form.copy(qualityMark = it)) },
                )
                Text(
                    stringResource(R.string.harvest_quality_mark_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FormTextField(stringResource(R.string.harvest_batch_extractor), form.extractorName, { update(form.copy(extractorName = it)) })
            FormTextField(stringResource(R.string.harvest_batch_honey_type), form.honeyType, { update(form.copy(honeyType = it)) })
            FormTextField(stringResource(R.string.harvest_batch_notes), form.notes, { update(form.copy(notes = it)) }, singleLine = false)
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_batch_delete_title),
            text = stringResource(R.string.harvest_batch_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}
