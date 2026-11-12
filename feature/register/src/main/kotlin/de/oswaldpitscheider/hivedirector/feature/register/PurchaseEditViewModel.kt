package de.oswaldpitscheider.hivedirector.feature.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.attachment.AddResult
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.MedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.model.validation.MedicinePurchaseInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed or picked (TR-01). */
data class PurchaseForm(
    val date: LocalDate,
    val product: String = "",
    val activeIngredient: String = "",
    val batchNumber: String = "",
    val supplier: String = "",
    val quantity: String = "",
    val notes: String = "",
)

/** Fields that can show an error message. */
enum class PurchaseField { DATE, PRODUCT }

/** A saved receipt with the state of its file (AT-05, AT-06). */
data class ReceiptItem(val attachment: Attachment, val file: AttachmentFileState)

/** TR-02, AT-03: why the last receipt was not added. */
enum class ReceiptMessage { LIMIT_REACHED, NOT_USABLE, PDF_TOO_LARGE }

data class PurchaseEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: PurchaseForm,
    val loading: Boolean = false,
    val errors: Map<PurchaseField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the purchase no longer exists. */
    val closed: Boolean = false,
    /** TR-02: the receipts of a saved purchase, in the order they were added. */
    val receipts: List<ReceiptItem> = emptyList(),
    /** TR-02: addresses of the receipts of a new purchase, attached when it is saved. */
    val pending: List<String> = emptyList(),
    val message: ReceiptMessage? = null,
    /** AT-07 */
    val noSyncHint: Boolean = false,
    /** AT-08: the receipt that waits for the confirmation of its removal. */
    val removingReceipt: UUID? = null,
) {
    val receiptCount: Int get() = receipts.size + pending.size
}

/** Records a new medicine purchase when [id] is null, otherwise edits it (TR-01, TR-02, TR-07). */
@HiltViewModel(assistedFactory = PurchaseEditViewModel.Factory::class)
class PurchaseEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val purchases: MedicinePurchaseRepository,
    private val adder: AttachmentAdder,
    attachments: AttachmentRepository,
    private val files: AttachmentFiles,
    sync: SyncService,
    private val captured: CapturedPhotos,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): PurchaseEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(PurchaseEditState(isNew = id == null, today = today, form = PurchaseForm(date = today), loading = id != null))
    val state: StateFlow<PurchaseEditState> = _state.asStateFlow()

    private var closeAfterHint = false

    init {
        // TR-02: photos taken with the camera in the app arrive while this form stays open behind the camera.
        captured.clear()
        viewModelScope.launch {
            captured.photos.collect { if (it.isNotEmpty()) addReceipts(captured.take()) }
        }
        if (id != null) {
            viewModelScope.launch {
                val purchase = purchases.observe(id).first()
                _state.update { if (purchase == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = purchase.toForm()) }
            }
            viewModelScope.launch {
                combine(attachments.observeReceipts(id), sync.status) { list, _ -> list }.collect { list ->
                    val present = files.keys()
                    val damaged = files.damagedKeys()
                    val items = list.map { receipt ->
                        ReceiptItem(receipt, if (receipt.fileKey in present) AttachmentFileState.LOADED else if (receipt.fileKey in damaged) AttachmentFileState.DAMAGED else AttachmentFileState.LOADING)
                    }
                    _state.update { it.copy(receipts = items) }
                }
            }
        }
    }

    fun update(form: PurchaseForm) = _state.update { it.copy(form = form) }

    /** TR-02: adds receipts to a saved purchase, or keeps them until a new one is saved. */
    fun addReceipts(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            if (id == null) {
                val room = (Attachment.MAX_RECEIPTS_PER_PURCHASE - _state.value.receiptCount).coerceAtLeast(0)
                _state.update {
                    it.copy(pending = it.pending + uris.take(room), message = if (uris.size > room) ReceiptMessage.LIMIT_REACHED else it.message)
                }
            } else {
                uris.forEach { uri -> if (!attach(id, uri)) return@launch }
            }
        }
    }

    /** Adds one receipt; false when the rest should not be tried (limit, purchase gone). */
    private suspend fun attach(purchaseId: UUID, uri: String): Boolean =
        when (val result = adder.add(AttachmentKind.RECEIPT, purchaseId, uri)) {
            is AddResult.Added -> {
                if (result.noSyncHint) _state.update { it.copy(noSyncHint = true) }
                true
            }
            is AddResult.NotImported -> {
                val message = if (result.error == ImportError.PDF_TOO_LARGE) ReceiptMessage.PDF_TOO_LARGE else ReceiptMessage.NOT_USABLE
                _state.update { it.copy(message = message) }
                true
            }
            is AddResult.Rejected -> {
                _state.update { it.copy(message = ReceiptMessage.LIMIT_REACHED) }
                false
            }
            AddResult.OwnerNotFound -> false
        }

    fun removePending(uri: String) = _state.update { it.copy(pending = it.pending - uri) }

    fun messageShown() = _state.update { it.copy(message = null) }

    /** AT-07: the hint was read; a purchase saved with its first receipts closes now. */
    fun dismissHint() = _state.update { it.copy(noSyncHint = false, closed = closeAfterHint || it.closed) }

    /** AT-08: asks before a receipt is removed. */
    fun requestRemoveReceipt(receiptId: UUID) = _state.update { it.copy(removingReceipt = receiptId) }

    fun dismissRemoveReceipt() = _state.update { it.copy(removingReceipt = null) }

    fun confirmRemoveReceipt() {
        val receiptId = _state.value.removingReceipt ?: return
        viewModelScope.launch {
            adder.remove(receiptId)
            _state.update { it.copy(removingReceipt = null) }
        }
    }

    /** The content of a receipt's file, for its thumbnail and the full-screen view. */
    suspend fun receiptBytes(fileKey: String): ByteArray? = files.read(fileKey)

    fun save() {
        val form = _state.value.form
        val input = MedicinePurchaseInput(
            product = form.product,
            activeIngredient = form.activeIngredient,
            batchNumber = form.batchNumber,
            purchasedOn = form.date,
            supplier = form.supplier,
            quantity = form.quantity,
            notes = form.notes,
        )
        viewModelScope.launch {
            val result = if (id == null) purchases.create(input) else purchases.update(id, input)
            if (result is WriteResult.Saved && id == null) {
                // TR-02: the receipts kept for a new purchase are attached now that it exists.
                for (uri in _state.value.pending) if (!attach(result.value.meta.id, uri)) break
                _state.update { it.copy(pending = emptyList()) }
            }
            closeAfterHint = _state.value.noSyncHint
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> it.copy(errors = emptyMap(), closed = !closeAfterHint)
                    WriteResult.NotFound -> it.copy(closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            purchases.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun MedicinePurchase.toForm() = PurchaseForm(
    date = purchasedOn,
    product = product,
    activeIngredient = activeIngredient.orEmpty(),
    batchNumber = batchNumber.orEmpty(),
    supplier = supplier.orEmpty(),
    quantity = quantity.orEmpty(),
    notes = notes.orEmpty(),
)

private fun Set<ValidationError>.toFieldErrors(): Map<PurchaseField, ValidationError> =
    mapNotNull { error ->
        when (error) {
            ValidationError.PRODUCT_MISSING -> PurchaseField.PRODUCT to error
            ValidationError.DATE_IN_FUTURE -> PurchaseField.DATE to error
            else -> null
        }
    }.toMap()
