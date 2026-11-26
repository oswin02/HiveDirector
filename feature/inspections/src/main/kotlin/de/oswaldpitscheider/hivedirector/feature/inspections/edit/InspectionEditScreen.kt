package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.ui.share.AttachmentSharing
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlock
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockActions
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockTexts
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.label
import de.oswaldpitscheider.hivedirector.feature.inspections.message
import java.util.UUID

@Composable
internal fun InspectionEditScreen(
    colonyId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    onTakePhoto: (remaining: Int) -> Unit,
    onOpenSync: () -> Unit,
    viewModel: InspectionEditViewModel = hiltViewModel<InspectionEditViewModel, InspectionEditViewModel.Factory>(
        key = "$colonyId/$id",
        creationCallback = { it.create(colonyId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.inspections_new else R.string.inspections_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InspectionFields(state, viewModel)
            InspectionPhotos(viewModel, onTakePhoto, onOpenSync)
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.inspections_delete_title),
            text = stringResource(R.string.inspections_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

/** The photos block with the camera, the gallery and sharing wired to Android (PH-01 to PH-03). */
@Composable
private fun InspectionPhotos(viewModel: InspectionEditViewModel, onTakePhoto: (Int) -> Unit, onOpenSync: () -> Unit) {
    val context = LocalContext.current
    val photos by viewModel.photos.state.collectAsStateWithLifecycle()
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        viewModel.photos.add(uris.map { it.toString() })
    }
    AttachmentBlock(
        state = photos,
        limit = viewModel.photos.limit,
        texts = AttachmentBlockTexts(
            title = stringResource(R.string.inspections_photos, photos.count, viewModel.photos.limit),
            limit = stringResource(R.string.inspections_photo_limit),
            removeText = stringResource(R.string.inspections_photo_remove_text),
            chooseLabel = stringResource(R.string.inspections_photo_gallery),
            notUsable = stringResource(R.string.inspections_photo_not_usable),
        ),
        actions = AttachmentBlockActions(
            loadSaved = viewModel.photos::bytes,
            onLoad = viewModel.photos::load,
            loadPending = { uri -> withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri.toUri())?.use { it.readBytes() } } },
            onTake = { onTakePhoto(viewModel.photos.limit - photos.count) },
            onChooseFile = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onOpenPdf = {},
            onShare = { sharePhoto(context, it) },
            onRequestRemove = viewModel.photos::requestRemove,
            onConfirmRemove = viewModel.photos::confirmRemove,
            onDismissRemove = viewModel.photos::dismissRemove,
            onRemovePending = viewModel.photos::removePending,
            onDismissHint = viewModel::dismissHint,
            onOpenSync = onOpenSync,
            onMessageShown = viewModel.photos::messageShown,
        ),
    )
}

/** PH-03: hands the stored file of a photo to the share sheet. */
private fun sharePhoto(context: Context, photo: Attachment) {
    AttachmentSharing.shareIntent(context, photo.fileKey, photo.mimeType)?.let(context::startActivity)
}

/** The fields of an inspection. */
@Composable
internal fun InspectionFields(state: InspectionEditState, viewModel: InspectionEditViewModel) {
    val form = state.form
    val update = viewModel::update
    Text(colonyLabel(state.colonyName), style = MaterialTheme.typography.titleMedium)
    FillFromTemplate(state.templates, viewModel::fillFrom)
    DateField(
        label = stringResource(R.string.inspections_date),
        date = form.date,
        latest = state.today,
        error = state.errors[InspectionField.DATE]?.let { stringResource(it.message()) },
        onPick = { update(form.copy(date = it)) },
    )
    ScaleField(
        label = stringResource(R.string.inspections_strength),
        value = form.strength,
        error = state.errors[InspectionField.STRENGTH]?.let { stringResource(it.message()) },
        onPick = viewModel::pickStrength,
    )
    FormTextField(
        label = stringResource(R.string.inspections_brood_frames),
        value = form.broodFrames,
        onValueChange = { update(form.copy(broodFrames = it)) },
        error = state.errors[InspectionField.BROOD_FRAMES]?.let { stringResource(it.message()) },
        wholeNumber = true,
    )
    YesNoField(stringResource(R.string.inspections_eggs_seen), form.eggsSeen) { update(form.copy(eggsSeen = it)) }
    YesNoField(stringResource(R.string.inspections_open_brood_seen), form.openBroodSeen) { update(form.copy(openBroodSeen = it)) }
    YesNoField(stringResource(R.string.inspections_capped_brood_seen), form.cappedBroodSeen) {
        update(form.copy(cappedBroodSeen = it))
    }
    YesNoField(stringResource(R.string.inspections_queen_seen), form.queenSeen) { update(form.copy(queenSeen = it)) }
    DropdownField(
        label = stringResource(R.string.inspections_queen_cells),
        options = InspectionEditViewModel.QUEEN_CELL_OPTIONS.map { it to stringResource(it.label()) },
        selected = form.queenCells,
        onSelect = { update(form.copy(queenCells = it)) },
    )
    YesNoField(stringResource(R.string.inspections_queenless_suspected), form.queenlessSuspected) {
        update(form.copy(queenlessSuspected = it))
    }
    ScaleField(
        label = stringResource(R.string.inspections_food_stores),
        value = form.foodStores,
        error = state.errors[InspectionField.FOOD_STORES]?.let { stringResource(it.message()) },
        onPick = viewModel::pickFoodStores,
    )
    // BT-01, BT-02: the breeding traits with the description of their scores.
    TraitField(Trait.GENTLENESS, form.gentleness) { update(form.copy(gentleness = it)) }
    TraitField(Trait.CALMNESS, form.calmness) { update(form.copy(calmness = it)) }
    TraitField(Trait.SWARM_TENDENCY, form.swarmTendency) { update(form.copy(swarmTendency = it)) }
    PersonField(
        label = stringResource(UiR.string.core_ui_person),
        none = stringResource(UiR.string.core_ui_person_none),
        options = state.persons,
        selected = form.personId,
        onSelect = { update(form.copy(personId = it)) },
    )
    FormTextField(
        label = stringResource(R.string.inspections_notes),
        value = form.notes,
        onValueChange = { update(form.copy(notes = it)) },
        singleLine = false,
    )
}

/** IN-03: 1 to 5, or nothing picked for "not assessed". */
@Composable
internal fun ScaleField(label: String, value: Int?, error: String?, onPick: (Int) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { number ->
                FilterChip(selected = value == number, onClick = { onPick(number) }, label = { Text("$number") })
            }
        }
        Text(
            error ?: stringResource(R.string.inspections_scale_hint),
            style = MaterialTheme.typography.bodySmall,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Yes, no, or nothing picked when it was not looked at. Tapping the picked answer clears it. */
@Composable
internal fun YesNoField(label: String, value: Boolean?, onChange: (Boolean?) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilterChip(
            selected = value == true,
            onClick = { onChange(if (value == true) null else true) },
            label = { Text(stringResource(UiR.string.core_ui_yes)) },
        )
        FilterChip(
            selected = value == false,
            onClick = { onChange(if (value == false) null else false) },
            label = { Text(stringResource(UiR.string.core_ui_no)) },
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** TP-12: sets the values of a template in the fields that are still empty. Not shown without inspection templates. */
@Composable
private fun FillFromTemplate(templates: List<Template>, onPick: (Template) -> Unit) {
    if (templates.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.inspections_fill_from_template))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            templates.forEach { template ->
                DropdownMenuItem(text = { Text(template.name) }, onClick = { open = false; onPick(template) })
            }
        }
    }
}
