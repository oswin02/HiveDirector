package de.oswaldpitscheider.hivedirector.feature.money

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.diagnostics.LocalErrorLog
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.format.formatPercent
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.share.AttachmentSharing
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlock
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockActions
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockTexts
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** Records a booking, or edits one (MO-01 to MO-04, MO-08). */
@Composable
internal fun BookingEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    onTakePhoto: (remaining: Int) -> Unit,
    onOpenSync: () -> Unit,
    viewModel: BookingEditViewModel = hiltViewModel<BookingEditViewModel, BookingEditViewModel.Factory>(
        key = "booking/$id",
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
    val title = if (state.isNew) R.string.money_booking_new else R.string.money_booking_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BookingType.entries.forEach { type ->
                    FilterChip(selected = form.type == type, onClick = { viewModel.update(form.copy(type = type)) }, label = { Text(stringResource(type.labelRes())) })
                }
            }
            DateField(
                label = stringResource(R.string.money_date),
                date = form.date,
                latest = state.today,
                error = state.errors[BookingField.DATE]?.let { stringResource(it.bookingMessage()) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            DropdownField(
                label = stringResource(R.string.money_category),
                options = BookingCategory.entries.filter { it.type == form.type }.map { it to stringResource(it.labelRes()) },
                selected = form.category,
                onSelect = { viewModel.update(form.copy(category = it)) },
                error = state.errors[BookingField.CATEGORY]?.let { stringResource(it.bookingMessage()) },
            )
            if (state.subcategories.isNotEmpty()) {
                val none = stringResource(R.string.money_subcategory_none)
                DropdownField(
                    label = stringResource(R.string.money_subcategory),
                    options = listOf<Pair<UUID?, String>>(null to none) + state.subcategories.map { it.meta.id to it.name },
                    selected = form.subcategoryId,
                    onSelect = { viewModel.update(form.copy(subcategoryId = it)) },
                    error = state.errors[BookingField.SUBCATEGORY]?.let { stringResource(it.bookingMessage()) },
                )
            }
            FormTextField(
                label = stringResource(R.string.money_amount),
                value = form.amount,
                onValueChange = { viewModel.update(form.copy(amount = it)) },
                error = state.errors[BookingField.AMOUNT]?.let { stringResource(it.bookingMessage()) },
                keyboardType = KeyboardType.Decimal,
            )
            FormTextField(
                label = stringResource(R.string.money_vat),
                value = form.vat,
                onValueChange = { viewModel.update(form.copy(vat = it)) },
                error = state.errors[BookingField.VAT]?.let { stringResource(vatMessage(it)) },
                keyboardType = KeyboardType.Decimal,
            )
            state.suggestedVatPermille?.let { permille ->
                OutlinedButton(onClick = viewModel::useSuggestedVat) { Text(stringResource(R.string.money_vat_suggestion, formatPercent(permille))) }
            }
            state.parts?.let { parts ->
                Text(
                    stringResource(R.string.money_net_vat, formatEuro(parts.netCents.toLong()), formatEuro(parts.vatCents.toLong())),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            FormTextField(
                label = stringResource(R.string.money_description),
                value = form.description,
                onValueChange = { viewModel.update(form.copy(description = it)) },
                error = state.errors[BookingField.DESCRIPTION]?.let { stringResource(it.bookingMessage()) },
                maxLength = Booking.DESCRIPTION_MAX_LENGTH,
            )
            if (state.canBookStock) StockSection(state, viewModel)
            FormTextField(
                label = stringResource(R.string.money_notes),
                value = form.notes,
                onValueChange = { viewModel.update(form.copy(notes = it)) },
                singleLine = false,
            )
            val receipts by viewModel.receipts.state.collectAsStateWithLifecycle()
            AttachmentBlock(
                state = receipts,
                limit = viewModel.receipts.limit,
                texts = AttachmentBlockTexts(
                    title = stringResource(R.string.money_receipts, receipts.count, viewModel.receipts.limit),
                    limit = stringResource(R.string.money_receipt_limit),
                    removeText = stringResource(R.string.money_receipt_remove_text),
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
                    onDismissHint = viewModel::dismissReceiptHint,
                    onOpenSync = onOpenSync,
                    onMessageShown = viewModel.receipts::messageShown,
                ),
            )
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.money_booking_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

/** MO-08: the item and the quantity an expense of material, feed or treatment books into the stock. */
@Composable
private fun StockSection(state: BookingEditState, viewModel: BookingEditViewModel) {
    val form = state.form
    val none = stringResource(R.string.money_stock_none)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.money_stock_title), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.money_stock_hint), style = MaterialTheme.typography.bodySmall)
        DropdownField(
            label = stringResource(R.string.money_stock_item),
            options = listOf<Pair<UUID?, String>>(null to none) + state.stockItems.map { it.id to it.name },
            selected = form.stockItemId,
            onSelect = { viewModel.update(form.copy(stockItemId = it)) },
            error = state.errors[BookingField.STOCK_ITEM]?.let { stringResource(it.bookingMessage()) },
        )
        val unit = state.stockItems.find { it.id == form.stockItemId }?.unit
        if (unit != null) {
            FormTextField(
                label = stringResource(R.string.money_stock_quantity, stringResource(unit.labelRes())),
                value = form.stockQuantity,
                onValueChange = { viewModel.update(form.copy(stockQuantity = it)) },
                error = state.errors[BookingField.STOCK_QUANTITY]?.let { stringResource(it.bookingMessage(stock = true)) },
                keyboardType = KeyboardType.Decimal,
            )
        }
    }
}

private fun vatMessage(error: de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError): Int = when (error) {
    de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.VAT_OUT_OF_RANGE -> R.string.money_error_vat_range
    de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NUMBER_TOO_MANY_DECIMALS -> R.string.money_error_vat_decimals
    else -> R.string.money_error_vat_number
}

private fun de.oswaldpitscheider.hivedirector.core.model.StockUnit.labelRes(): Int = when (this) {
    de.oswaldpitscheider.hivedirector.core.model.StockUnit.PIECE -> R.string.money_unit_piece
    de.oswaldpitscheider.hivedirector.core.model.StockUnit.KG -> R.string.money_unit_kg
    de.oswaldpitscheider.hivedirector.core.model.StockUnit.LITRE -> R.string.money_unit_litre
}
