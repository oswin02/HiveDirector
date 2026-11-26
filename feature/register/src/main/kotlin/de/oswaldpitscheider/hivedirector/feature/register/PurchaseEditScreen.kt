package de.oswaldpitscheider.hivedirector.feature.register

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import de.oswaldpitscheider.hivedirector.core.ui.diagnostics.LocalErrorLog
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.share.AttachmentSharing
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlock
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockActions
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockTexts
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** Records a new medicine purchase, or edits one (TR-01, TR-02, TR-07). */
@Composable
internal fun PurchaseEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    onTakePhoto: (remaining: Int) -> Unit,
    onOpenSync: () -> Unit,
    viewModel: PurchaseEditViewModel = hiltViewModel<PurchaseEditViewModel, PurchaseEditViewModel.Factory>(
        key = "purchase/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val context = LocalContext.current
    val log = LocalErrorLog.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.receipts.add(uris.map { it.toString() })
    }

    val title = if (state.isNew) R.string.register_new_purchase else R.string.register_edit_purchase
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PurchaseFields(state, viewModel)
            val receipts by viewModel.receipts.state.collectAsStateWithLifecycle()
            AttachmentBlock(
                state = receipts,
                limit = viewModel.receipts.limit,
                texts = AttachmentBlockTexts(
                    title = stringResource(R.string.register_receipts, receipts.count, viewModel.receipts.limit),
                    limit = stringResource(R.string.register_receipt_limit),
                    removeText = stringResource(R.string.register_receipt_remove_text),
                ),
                actions = AttachmentBlockActions(
                    loadSaved = viewModel.receipts::bytes,
                    onLoad = viewModel.receipts::load,
                    onTake = { onTakePhoto(viewModel.receipts.limit - receipts.count) },
                    onChooseFile = { picker.launch(arrayOf("image/*", "application/pdf")) },
                    onOpenPdf = { AttachmentSharing.open(context, it.fileKey, it.mimeType, share = false, log) },
                    onShare = { AttachmentSharing.open(context, it.fileKey, it.mimeType, share = true, log) },
                    onRequestRemove = viewModel.receipts::requestRemove,
                    onConfirmRemove = viewModel.receipts::confirmRemove,
                    onDismissRemove = viewModel.receipts::dismissRemove,
                    onRemovePending = viewModel.receipts::removePending,
                    onDismissHint = viewModel::dismissHint,
                    onOpenSync = onOpenSync,
                    onMessageShown = viewModel.receipts::messageShown,
                ),
            )
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.register_delete_title),
            text = stringResource(R.string.register_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

@Composable
private fun PurchaseFields(state: PurchaseEditState, viewModel: PurchaseEditViewModel) {
    val form = state.form
    val update = viewModel::update
    FormTextField(
        label = stringResource(R.string.register_product),
        value = form.product,
        onValueChange = { update(form.copy(product = it)) },
        error = state.errors[PurchaseField.PRODUCT]?.let { stringResource(it.message()) },
    )
    DateField(
        label = stringResource(R.string.register_purchased_on),
        date = form.date,
        latest = state.today,
        error = state.errors[PurchaseField.DATE]?.let { stringResource(it.message()) },
        onPick = { update(form.copy(date = it)) },
    )
    FormTextField(stringResource(R.string.register_active_ingredient), form.activeIngredient, { update(form.copy(activeIngredient = it)) })
    FormTextField(stringResource(R.string.register_batch_number), form.batchNumber, { update(form.copy(batchNumber = it)) })
    FormTextField(stringResource(R.string.register_supplier), form.supplier, { update(form.copy(supplier = it)) })
    FormTextField(
        label = stringResource(R.string.register_quantity),
        value = form.quantity,
        onValueChange = { update(form.copy(quantity = it)) },
        hint = stringResource(R.string.register_quantity_hint),
    )
    FormTextField(stringResource(R.string.register_notes), form.notes, { update(form.copy(notes = it)) }, singleLine = false)
}

private fun ValidationError.message(): Int = when (this) {
    ValidationError.PRODUCT_MISSING -> R.string.register_error_product
    else -> R.string.register_error_date_future
}

