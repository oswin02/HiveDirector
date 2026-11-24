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
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.MedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.model.validation.MedicinePurchaseInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

data class PurchaseEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: PurchaseForm,
    val loading: Boolean = false,
    val errors: Map<PurchaseField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the purchase no longer exists. */
    val closed: Boolean = false,
)

/** Records a new medicine purchase when [id] is null, otherwise edits it (TR-01, TR-02, TR-07). */
@HiltViewModel(assistedFactory = PurchaseEditViewModel.Factory::class)
class PurchaseEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val purchases: MedicinePurchaseRepository,
    adder: AttachmentAdder,
    attachments: AttachmentRepository,
    files: AttachmentFiles,
    sync: SyncService,
    captured: CapturedPhotos,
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

    /** TR-02: the receipts of the purchase, up to five; kept as pending while the purchase is new. */
    val receipts = AttachmentBlockController(
        AttachmentKind.RECEIPT, Attachment.MAX_RECEIPTS_PER_PURCHASE, viewModelScope, adder, files, sync, captured,
    ) { attachments.observeReceipts(it) }.also { controller -> id?.let(controller::owner) }

    private var closeAfterHint = false

    init {
        if (id != null) {
            viewModelScope.launch {
                val purchase = purchases.observe(id).first()
                _state.update { if (purchase == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = purchase.toForm()) }
            }
        }
    }

    fun update(form: PurchaseForm) = _state.update { it.copy(form = form) }

    /** AT-07: the hint was read; a purchase saved with its first receipts closes now. */
    fun dismissHint() {
        receipts.dismissHint()
        _state.update { it.copy(closed = closeAfterHint || it.closed) }
    }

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
                receipts.attachPending(result.value.meta.id)
            }
            closeAfterHint = receipts.state.value.noSyncHint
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
