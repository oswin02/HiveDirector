package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.kilograms
import de.oswaldpitscheider.hivedirector.feature.harvest.message
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * HV-22: date, person, the open removals that were extracted and the amount of an extraction; the amount starts with
 * their estimate. HV-23: asks whether the honey type of the batch changes.
 */
@Composable
internal fun ExtractionEditScreen(
    batchId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    viewModel: ExtractionEditViewModel = hiltViewModel<ExtractionEditViewModel, ExtractionEditViewModel.Factory>(
        key = "extraction/$batchId/$id",
        creationCallback = { it.create(batchId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.harvest_extraction_new else R.string.harvest_extraction_edit
    ReadableScaffold(topBar = { AppTopBar(listOfNotNull(stringResource(title), state.batchCode).joinToString(" · "), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val dates = rememberDateFormatter()
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DateField(
                label = stringResource(R.string.harvest_extraction_date),
                date = form.date,
                latest = state.today,
                error = state.errors[ExtractionField.DATE]?.let { stringResource(it.message()) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            PersonField(
                label = stringResource(UiR.string.core_ui_person),
                none = stringResource(UiR.string.core_ui_person_none),
                options = state.persons,
                selected = form.personId,
                onSelect = { viewModel.update(form.copy(personId = it)) },
            )
            Text(stringResource(R.string.harvest_extraction_removals), style = MaterialTheme.typography.titleMedium)
            if (state.available.isEmpty()) {
                Text(stringResource(R.string.harvest_extraction_removals_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.available.forEach { removal ->
                ListItem(
                    leadingContent = { Checkbox(checked = removal.id in form.selected, onCheckedChange = { viewModel.toggle(removal.id) }) },
                    headlineContent = { Text(colonyLabel(removal.colonyName)) },
                    supportingContent = {
                        Text(
                            listOfNotNull(
                                dates.format(removal.date),
                                removal.combs?.let { pluralStringResource(R.plurals.harvest_removal_combs_count, it, it) },
                                removal.honeyType,
                            ).joinToString(" · "),
                        )
                    },
                    trailingContent = { removal.amount?.let { Text(kilograms(it)) } },
                    modifier = Modifier.clickable { viewModel.toggle(removal.id) },
                )
            }
            state.estimate?.let {
                Text(stringResource(R.string.harvest_extraction_estimate, kilograms(it)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            FormTextField(
                label = stringResource(R.string.harvest_extraction_amount),
                value = form.amountKg,
                onValueChange = { viewModel.update(form.copy(amountKg = it)) },
                error = state.errors[ExtractionField.AMOUNT]?.let { stringResource(it.message()) },
            )
            // HQ-17, HQ-18: the value read from the refractometer, judged by the water limit of the batch.
            FormTextField(
                label = stringResource(R.string.harvest_quality_water),
                value = form.water,
                onValueChange = { viewModel.update(form.copy(water = it)) },
                error = state.errors[ExtractionField.WATER]?.let { stringResource(it.qualityMessage()) },
                hint = stringResource(R.string.harvest_quality_water_hint),
            )
            state.waterVerdict?.let { verdict ->
                Text(
                    if (verdict == Verdict.TOO_HIGH) stringResource(R.string.harvest_quality_water_too_high) else verdictLabel(verdict),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (verdict == Verdict.TOO_HIGH) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    state.question?.let { question -> TypeQuestionDialog(question, viewModel) }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_extraction_delete_title),
            text = stringResource(R.string.harvest_extraction_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

/** HV-23: the types offered one by one, "Keep" always. */
@Composable
private fun TypeQuestionDialog(question: TypeQuestion, viewModel: ExtractionEditViewModel) {
    AlertDialog(
        onDismissRequest = { viewModel.answer(null) },
        title = { Text(stringResource(R.string.harvest_type_question_title)) },
        text = {
            Column {
                Text(
                    question.batchType?.let { stringResource(R.string.harvest_type_question_text, it) }
                        ?: stringResource(R.string.harvest_type_question_text_none),
                )
                question.types.forEach { type -> TextButton(onClick = { viewModel.answer(type) }) { Text(type) } }
            }
        },
        confirmButton = { TextButton(onClick = { viewModel.answer(null) }) { Text(stringResource(R.string.harvest_type_keep)) } },
    )
}
