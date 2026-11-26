package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungSample
import de.oswaldpitscheider.hivedirector.core.model.KoerungTrait
import de.oswaldpitscheider.hivedirector.core.model.calculation.KoerungLimits
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlock
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockActions
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockTexts
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.diagnostics.LocalErrorLog
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.share.AttachmentSharing
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** KO-01 to KO-04: records, changes or deletes a Körung result; the shares and the limits show while the counts are typed. */
@Composable
internal fun KoerungEditScreen(
    id: UUID?,
    queenId: UUID?,
    onClose: () -> Unit,
    onTakePhoto: (remaining: Int) -> Unit,
    onOpenSync: () -> Unit,
    viewModel: KoerungEditViewModel = hiltViewModel<KoerungEditViewModel, KoerungEditViewModel.Factory>(
        key = "koerung/$id/$queenId",
        creationCallback = { it.create(id, queenId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val papers by viewModel.papers.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val log = LocalErrorLog.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> viewModel.papers.add(uris.map { it.toString() }) }
    ReadableScaffold(topBar = { AppTopBar(stringResource(if (state.isNew) R.string.queens_koerung_new else R.string.queens_koerung_edit), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        @Composable fun error(field: KoerungField) = state.errors[field]?.let { stringResource(it.message()) }
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.queens_koerung_intro), style = MaterialTheme.typography.bodyMedium)
            DateField(
                label = stringResource(R.string.queens_test_date),
                date = form.date,
                error = error(KoerungField.DATE),
                onPick = { viewModel.update(form.copy(date = it)) },
                latest = state.today,
            )
            DropdownField(
                label = stringResource(R.string.queens_koerung_kind),
                options = KoerungKind.entries.map { it to stringResource(it.label()) },
                selected = form.kind,
                onSelect = { viewModel.update(form.copy(kind = it)) },
            )
            Section(R.string.queens_koerung_samples_title, R.string.queens_koerung_samples_info)
            FormTextField(stringResource(R.string.queens_koerung_workers), form.workers, { viewModel.update(form.copy(workers = it)) }, error = error(KoerungField.SAMPLE), wholeNumber = true)
            FormTextField(stringResource(R.string.queens_koerung_drones), form.drones, { viewModel.update(form.copy(drones = it)) }, error = error(KoerungField.SAMPLE), wholeNumber = true)
            Section(R.string.queens_koerung_means_title, R.string.queens_koerung_means_info)
            FormTextField(stringResource(R.string.queens_koerung_cubital), form.cubital, { viewModel.update(form.copy(cubital = it)) }, error = error(KoerungField.MEANS))
            FormTextField(stringResource(R.string.queens_koerung_hantel), form.hantel, { viewModel.update(form.copy(hantel = it)) }, error = error(KoerungField.MEANS))
            FormTextField(stringResource(R.string.queens_koerung_discoidal), form.discoidal, { viewModel.update(form.copy(discoidal = it)) }, error = error(KoerungField.MEANS))
            error(KoerungField.COUNTS)?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            KoerungSection.entries.filter { it.traits.isNotEmpty() }.forEach { section ->
                Section(section.title(), section.info())
                section.traits.forEach { trait ->
                    TraitFields(trait, state, onCount = { count, text -> viewModel.update(form.copy(counts = form.counts + (count to text))) })
                }
            }
            KoerungVerdict(state.withinLimits, state.outside)
            // KO-05: the Körung reports, shown in the simplified view too (opened from elsewhere) but then neither added nor removed (QN-17).
            AttachmentBlock(
                state = papers,
                limit = viewModel.papers.limit,
                texts = AttachmentBlockTexts(
                    title = stringResource(R.string.queens_koerung_papers_title, papers.count, viewModel.papers.limit),
                    limit = stringResource(R.string.queens_koerung_papers_limit, viewModel.papers.limit),
                    removeText = stringResource(R.string.queens_koerung_papers_remove),
                ),
                actions = AttachmentBlockActions(
                    loadSaved = viewModel.papers::bytes,
                    onLoad = viewModel.papers::load,
                    onTake = { onTakePhoto(viewModel.papers.limit - papers.count) },
                    onChooseFile = { picker.launch(arrayOf("image/*", "application/pdf")) },
                    onOpenPdf = { AttachmentSharing.open(context, it.fileKey, it.mimeType, share = false, log) },
                    onShare = { AttachmentSharing.open(context, it.fileKey, it.mimeType, share = true, log) },
                    onRequestRemove = viewModel.papers::requestRemove,
                    onConfirmRemove = viewModel.papers::confirmRemove,
                    onDismissRemove = viewModel.papers::dismissRemove,
                    onRemovePending = viewModel.papers::removePending,
                    onDismissHint = viewModel::dismissHint,
                    onOpenSync = onOpenSync,
                    onMessageShown = viewModel.papers::messageShown,
                ),
                editable = state.extended,
            )
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.queens_delete_koerung), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

/** KO-07: the heading of a part of the form with one sentence of explanation. */
@Composable
private fun Section(@StringRes title: Int, @StringRes info: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(info), style = MaterialTheme.typography.bodyMedium)
    }
}

/** KO-07, KO-03, KO-04: a trait with its explanation, the individuals counted against the sample, and a field per class with its limit and share. */
@Composable
private fun TraitFields(trait: KoerungTrait, state: KoerungState, onCount: (KoerungCount, String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        Text(stringResource(trait.label()), style = MaterialTheme.typography.titleSmall)
        trait.infoText()?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
        state.counted[trait]?.let { counted ->
            val over = counted.sample != null && counted.counted > counted.sample
            Text(
                if (counted.sample == null) stringResource(R.string.queens_koerung_counted, counted.counted)
                else stringResource(R.string.queens_koerung_counted_of, counted.counted, counted.sample),
                style = MaterialTheme.typography.bodySmall,
                color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        }
        KoerungCount.of(trait).forEach { count ->
            val limit = KoerungLimits.of(count)
            FormTextField(
                label = stringResource(count.label()),
                value = state.form.counts[count].orEmpty(),
                onValueChange = { onCount(count, it) },
                wholeNumber = true,
                hint = limit?.let { stringResource(R.string.queens_koerung_limit, it.maxPercent, stringResource(it.source.label())) },
            )
            state.shares[trait]?.firstOrNull { it.count == count }?.let { share ->
                val outside = count in state.outside
                Text(
                    stringResource(R.string.queens_koerung_share, stringResource(count.label()), percentText(share.percent)) +
                        if (limit == null) "" else " · " + stringResource(if (outside) R.string.queens_koerung_outside else R.string.queens_koerung_within),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (outside) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** KO-07, KO-03: the verdict names the classes outside the limits and says that it is no approval. */
@Composable
internal fun KoerungVerdict(withinLimits: Boolean?, outside: List<KoerungCount>) {
    if (withinLimits == null) return
    val names = outside.map { stringResource(it.label()) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 8.dp)) {
        Text(
            if (withinLimits) stringResource(R.string.queens_koerung_verdict_within)
            else stringResource(R.string.queens_koerung_verdict_outside, names.joinToString(", ")),
            style = MaterialTheme.typography.titleMedium,
            color = if (withinLimits) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
        )
        Text(stringResource(R.string.queens_koerung_not_approval), style = MaterialTheme.typography.bodySmall)
    }
}

/** KO-07: the parts of the form that hold traits; the samples and the wing measurements hold none. */
internal enum class KoerungSection(val traits: List<KoerungTrait>) {
    SAMPLES(emptyList()),
    MEANS(emptyList()),
    WORKERS(KoerungTrait.entries.filter { it.sample == KoerungSample.WORKERS }),
    DRONES(KoerungTrait.entries.filter { it.sample == KoerungSample.DRONES }),
}

@StringRes
private fun KoerungSection.title(): Int = when (this) {
    KoerungSection.SAMPLES -> R.string.queens_koerung_samples_title
    KoerungSection.MEANS -> R.string.queens_koerung_means_title
    KoerungSection.WORKERS -> R.string.queens_koerung_workers_title
    KoerungSection.DRONES -> R.string.queens_koerung_drones_title
}

@StringRes
private fun KoerungSection.info(): Int = when (this) {
    KoerungSection.SAMPLES -> R.string.queens_koerung_samples_info
    KoerungSection.MEANS -> R.string.queens_koerung_means_info
    KoerungSection.WORKERS -> R.string.queens_koerung_workers_info
    KoerungSection.DRONES -> R.string.queens_koerung_drones_info
}

/** KO-07: what a trait is in a few words; none for the traits that no source explains (open questions). */
@StringRes
internal fun KoerungTrait.infoText(): Int? = when (this) {
    KoerungTrait.HAIR_LENGTH -> R.string.queens_koerung_trait_hair_info
    KoerungTrait.FELT_BAND -> R.string.queens_koerung_trait_felt_info
    KoerungTrait.WORKER_MARKS, KoerungTrait.HAIR_COLOUR, KoerungTrait.DRONE_MARKS -> null
}
