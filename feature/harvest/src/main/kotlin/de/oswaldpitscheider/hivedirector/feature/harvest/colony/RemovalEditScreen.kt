package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyRemovals
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.CountField
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.kilograms
import de.oswaldpitscheider.hivedirector.feature.harvest.message
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** HV-13, HV-19: the honey removal of a colony, new or edited; the estimate follows from the combs (HV-17). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RemovalEditScreen(
    colonyId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    viewModel: RemovalEditViewModel = hiltViewModel<RemovalEditViewModel, RemovalEditViewModel.Factory>(
        key = "removal/$colonyId/$id",
        creationCallback = { it.create(colonyId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.harvest_removal_new else R.string.harvest_removal_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val update = viewModel::update
        val estimate = HoneyRemovals.estimate(form.combs, state.combWeight)
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(colonyLabel(state.colonyName), style = MaterialTheme.typography.titleMedium)
            if (!state.allowed) Text(stringResource(R.string.harvest_removal_not_allowed), color = MaterialTheme.colorScheme.error)
            DateField(
                label = stringResource(R.string.harvest_removal_date),
                date = form.date,
                latest = state.today,
                error = state.errors[RemovalField.DATE]?.let { stringResource(it.message()) },
                onPick = { update(form.copy(date = it)) },
            )
            PersonField(
                label = stringResource(UiR.string.core_ui_person),
                none = stringResource(UiR.string.core_ui_person_none),
                options = state.persons,
                selected = form.personId,
                onSelect = { update(form.copy(personId = it)) },
            )
            Column {
                FormTextField(
                    label = stringResource(R.string.harvest_removal_honey_type),
                    value = form.honeyType,
                    onValueChange = { update(form.copy(honeyType = it)) },
                )
                // HV-23: the types used before.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.honeyTypes.forEach { type ->
                        AssistChip(onClick = { update(form.copy(honeyType = type)) }, label = { Text(type) })
                    }
                }
            }
            Column {
                CountField(
                    label = stringResource(R.string.harvest_removal_combs),
                    value = form.combs,
                    onValueChange = { update(form.copy(combs = it)) },
                    range = HarvestRemoval.COMBS,
                    error = state.errors[RemovalField.COMBS]?.let { stringResource(it.message()) },
                )
                // HV-17: the estimate follows the combs while they are typed.
                estimate?.let {
                    Text(stringResource(R.string.harvest_removal_estimate_live, kilograms(it)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                // HV-16: only full combs of the honey chamber count.
                Text(stringResource(R.string.harvest_removal_combs_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                // HV-17: without a weight of the hive type there is no estimate.
                if (state.combWeight == null) {
                    Text(stringResource(R.string.harvest_removal_no_weight), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FormTextField(
                label = stringResource(R.string.harvest_removal_amount),
                value = form.amountKg,
                onValueChange = { update(form.copy(amountKg = it)) },
                error = state.errors[RemovalField.AMOUNT]?.let { stringResource(it.message()) },
                hint = stringResource(R.string.harvest_removal_amount_hint),
                placeholder = estimate?.let { kilograms(it) },
            )
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_removal_delete_title),
            text = stringResource(R.string.harvest_removal_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}
