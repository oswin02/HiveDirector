package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.kilograms
import de.oswaldpitscheider.hivedirector.feature.harvest.message
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import java.time.LocalDate
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** A batch with its total and entries (HV-03–HV-06, HV-09). */
@Composable
internal fun BatchDetailScreen(
    id: UUID,
    onEdit: () -> Unit,
    /** HV-22: records an extraction in this batch. */
    onRecordExtraction: () -> Unit,
    onOpenExtraction: (UUID) -> Unit,
    /** HQ-03: adds an analysis to this batch, or opens one. */
    onAddAnalysis: () -> Unit,
    onOpenAnalysis: (UUID) -> Unit,
    /** HQ-07, HQ-09: fillings and re-liquefyings of this batch. */
    onAddFilling: () -> Unit,
    onOpenFilling: (UUID) -> Unit,
    onAddLiquefaction: () -> Unit,
    onOpenLiquefaction: (UUID) -> Unit,
    /** HQ-15: adds a cleaning for a day of work, or opens one. */
    onAddCleaning: (LocalDate) -> Unit,
    onOpenCleaning: (UUID) -> Unit,
    onClose: () -> Unit,
    /** HV-32: the open tasks of a container, from another feature. */
    containerTasks: @Composable (containerId: UUID) -> Unit = {},
    /** SA-11: the way to the batch's stock and sales, from the sales feature; nothing while the business area is closed. */
    businessLink: @Composable (batchId: UUID) -> Unit = {},
    viewModel: BatchDetailViewModel = hiltViewModel<BatchDetailViewModel, BatchDetailViewModel.Factory>(
        key = "batch-detail/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val content = state.content
    ReadableScaffold(topBar = { AppTopBar(content?.batch?.code.orEmpty(), onBack = onClose) }) { padding ->
        if (content == null) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val dates = rememberDateFormatter()
        val batch = content.batch
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            FactItem(stringResource(R.string.harvest_total), kilograms(content.total))
            FactItem(stringResource(R.string.harvest_batch_date), dates.format(batch.date))
            batch.extractorName?.let { FactItem(stringResource(R.string.harvest_batch_extractor), it) }
            batch.honeyType?.let { FactItem(stringResource(R.string.harvest_batch_honey_type), it) }
            batch.qualityClass?.let { FactItem(stringResource(R.string.harvest_quality_class), qualityClassLabel(it)) }
            if (batch.qualityMark) FactItem(stringResource(R.string.harvest_quality_mark), stringResource(R.string.harvest_quality_mark_on))
            content.outsideLimits?.let {
                Text(
                    if (it == 0) stringResource(R.string.harvest_quality_verdict_ok) else stringResource(R.string.harvest_quality_verdict_outside, it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (it == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
            if (content.heatedTooHigh) {
                Text(stringResource(R.string.harvest_quality_heated), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            if (content.storedTooLong) {
                Text(stringResource(R.string.harvest_quality_stored), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            if (content.analysisMissing) {
                Text(stringResource(R.string.harvest_quality_analysis_missing), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            businessLink(batch.meta.id)
            content.meanWater?.let { mean ->
                Text(
                    stringResource(R.string.harvest_quality_mean_water, milli(mean)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (content.meanWaterVerdict == Verdict.TOO_HIGH) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            content.container?.let { container ->
                val name = when (container) {
                    is ContainerLabel.Named -> container.name
                    ContainerLabel.Deleted -> stringResource(R.string.harvest_batch_container_deleted)
                }
                FactItem(
                    stringResource(R.string.harvest_batch_container),
                    content.emptiedOn?.let { stringResource(R.string.harvest_batch_container_emptied, name, dates.format(it)) } ?: name,
                )
                if (content.canEmpty) {
                    OutlinedButton(onClick = viewModel::emptyContainer, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(stringResource(R.string.harvest_batch_container_empty))
                    }
                }
            }
            batch.notes?.let { FactItem(stringResource(R.string.harvest_batch_notes), it) }
            // HV-32: the work on the container while the batch is in it.
            content.tasksOf?.let { containerTasks(it) }

            content.estimate?.let {
                Text(
                    stringResource(R.string.harvest_estimate_of_removals, kilograms(it)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // HV-22, HV-25: the runs of extracting; the amount of the batch is their sum and the entries below.
            Text(stringResource(R.string.harvest_extractions), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            Button(onClick = onRecordExtraction, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(stringResource(R.string.harvest_extraction_record))
            }
            if (content.extractions.isEmpty()) {
                Text(stringResource(R.string.harvest_extractions_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content.extractions.forEach { row ->
                ListItem(
                    headlineContent = { Text(dates.format(row.date)) },
                    supportingContent = {
                        Text(
                            listOfNotNull(
                                row.personName,
                                row.removals.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.harvest_extraction_removals_count, it, it) },
                                row.waterMilli?.let { stringResource(R.string.harvest_quality_water_row, milli(it)) + (row.waterVerdict?.takeIf { v -> v == Verdict.TOO_HIGH }?.let { v -> " · " + verdictLabel(v) }.orEmpty()) },
                            ).joinToString(" · "),
                        )
                    },
                    trailingContent = { Text(kilograms(row.amount)) },
                    modifier = Modifier.clickable { onOpenExtraction(row.id) },
                )
                CleaningsOfDay(row.date, row.cleanings, row.cleaningMissing, onAddCleaning, onOpenCleaning)
                HorizontalDivider()
            }

            // HQ-03, HQ-06: the lab analyses of the batch with their lab reports.
            Text(stringResource(R.string.harvest_quality_analyses), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            Button(onClick = onAddAnalysis, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(stringResource(R.string.harvest_quality_analysis_add))
            }
            // The same message once on a screen: "No analysis this year" at the top already says it.
            if (content.analyses.isEmpty() && !content.analysisMissing) {
                Text(stringResource(R.string.harvest_quality_analyses_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content.analyses.forEach { row ->
                ListItem(
                    headlineContent = { Text(dates.format(row.date)) },
                    supportingContent = {
                        Text(
                            listOfNotNull(
                                row.lab,
                                row.reports.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.harvest_quality_reports, it, it) },
                                row.outsideLimits.takeIf { it > 0 }?.let { stringResource(R.string.harvest_quality_verdict_outside, it) },
                            ).joinToString(" · "),
                        )
                    },
                    modifier = Modifier.clickable { onOpenAnalysis(row.id) },
                )
                HorizontalDivider()
            }

            // HQ-07, HQ-08: the honey filled into jars with its label numbers.
            Text(stringResource(R.string.harvest_fillings), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            Button(onClick = onAddFilling, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(stringResource(R.string.harvest_filling_add))
            }
            if (content.fillings.isEmpty()) {
                Text(stringResource(R.string.harvest_fillings_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content.fillings.forEach { row ->
                ListItem(
                    headlineContent = { Text(dates.format(row.date)) },
                    supportingContent = {
                        Text(
                            listOfNotNull(
                                row.labelFrom?.let { from -> row.labelTo?.let { to -> stringResource(R.string.harvest_filling_row_labels, from, to) } },
                                row.jarGrams?.let { stringResource(R.string.harvest_filling_row_size, it) },
                            ).joinToString(" · "),
                        )
                    },
                    trailingContent = { Text(pluralStringResource(R.plurals.harvest_filling_row_jars, row.jars, row.jars)) },
                    modifier = Modifier.clickable { onOpenFilling(row.id) },
                )
                CleaningsOfDay(row.date, row.cleanings, row.cleaningMissing, onAddCleaning, onOpenCleaning)
                HorizontalDivider()
            }

            // HQ-09: warming the honey to make it liquid again; above 40 °C it no longer meets the Pflichtenheft.
            Text(stringResource(R.string.harvest_liquefactions), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            Button(onClick = onAddLiquefaction, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(stringResource(R.string.harvest_liquefaction_add))
            }
            if (content.liquefactions.isEmpty()) {
                Text(stringResource(R.string.harvest_liquefactions_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content.liquefactions.forEach { row ->
                ListItem(
                    headlineContent = { Text(dates.format(row.date)) },
                    supportingContent = { Text(listOfNotNull(row.device, stringResource(R.string.harvest_quality_heated).takeIf { row.aboveLimit }).joinToString(" · ")) },
                    trailingContent = { Text(stringResource(R.string.harvest_liquefaction_row, row.honeyCelsius)) },
                    modifier = Modifier.clickable { onOpenLiquefaction(row.id) },
                )
                HorizontalDivider()
            }

            Text(stringResource(R.string.harvest_entries), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            Button(onClick = viewModel::addEntry, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(stringResource(R.string.harvest_entry_add))
            }
            if (content.entries.isEmpty()) {
                Text(
                    stringResource(R.string.harvest_entries_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            content.entries.forEach { row ->
                ListItem(
                    headlineContent = { Text(sourceLabel(row.source)) },
                    trailingContent = { Text(kilograms(row.amount)) },
                    modifier = Modifier.clickable { viewModel.openEntry(row.id) },
                )
                HorizontalDivider()
            }
            OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Text(stringResource(UiR.string.core_ui_edit))
            }
        }
    }

    state.dialog?.let { dialog -> EntryDialog(dialog, viewModel) }
}

@Composable
private fun sourceLabel(source: EntrySource): String = when (source) {
    is EntrySource.Colony -> listOfNotNull(colonyLabel(source.name), source.apiaryName).joinToString(" · ")
    EntrySource.WholeExtractor -> stringResource(R.string.harvest_whole_extractor)
    EntrySource.DeletedColony -> stringResource(R.string.harvest_deleted_colony)
}

/** Adds or changes one entry; "save and next" keeps it open for the next colony. */
@Composable
private fun EntryDialog(dialog: EntryDialog, viewModel: BatchDetailViewModel) {
    val form = dialog.form
    val whole = stringResource(R.string.harvest_whole_extractor)
    val isNew = dialog.entryId == null
    AlertDialog(
        onDismissRequest = viewModel::dismissEntry,
        title = { Text(stringResource(if (isNew) R.string.harvest_entry_new else R.string.harvest_entry_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PickerField(
                    label = stringResource(R.string.harvest_entry_colony),
                    options = dialog.colonies.map { (colonyId, name) -> colonyId to (if (colonyId == null) whole else colonyLabel(name)) },
                    selected = form.colonyId,
                    onSelect = { viewModel.updateEntry(form.copy(colonyId = it)) },
                )
                FormTextField(
                    label = stringResource(R.string.harvest_entry_amount),
                    value = form.amountKg,
                    onValueChange = { viewModel.updateEntry(form.copy(amountKg = it)) },
                    error = dialog.error?.let { stringResource(it.message()) },
                )
            }
        },
        confirmButton = {
            Row {
                if (isNew) {
                    TextButton(onClick = { viewModel.saveEntry(next = true) }) { Text(stringResource(R.string.harvest_entry_save_next)) }
                }
                TextButton(onClick = { viewModel.saveEntry(next = false) }) { Text(stringResource(UiR.string.core_ui_save)) }
            }
        },
        dismissButton = {
            Row {
                if (!isNew) {
                    TextButton(onClick = viewModel::requestDeleteEntry) { Text(stringResource(UiR.string.core_ui_delete)) }
                }
                TextButton(onClick = viewModel::dismissEntry) { Text(stringResource(UiR.string.core_ui_cancel)) }
            }
        },
    )
    if (dialog.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_entry_delete_title),
            text = stringResource(R.string.harvest_entry_delete_text),
            onConfirm = viewModel::deleteEntry,
            onDismiss = viewModel::dismissDeleteEntry,
        )
    }
}

/** HQ-15, HQ-16: the cleanings of the day of a piece of work, the hint when a batch with the mark has none, and "Add cleaning". */
@Composable
private fun CleaningsOfDay(
    date: LocalDate,
    cleanings: List<CleaningRef>,
    missing: Boolean,
    onAdd: (LocalDate) -> Unit,
    onOpen: (UUID) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        cleanings.forEach { cleaning ->
            Text(
                stringResource(R.string.harvest_cleaning_of_day, cleaningSummary(cleaning.cleaned, cleaning.checked, cleaning.agent)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable { onOpen(cleaning.id) }.padding(vertical = 4.dp),
            )
        }
        if (missing) Text(stringResource(R.string.harvest_cleaning_missing), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = { onAdd(date) }) { Text(stringResource(R.string.harvest_cleaning_add)) }
    }
}
