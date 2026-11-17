package de.oswaldpitscheider.hivedirector.core.model.attachment

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** A saved receipt with the state of its file (AT-05, AT-06). */
data class ReceiptItem(val attachment: Attachment, val file: AttachmentFileState)

/** TR-02, MO-05, AT-03: why the last receipt was not added. */
enum class ReceiptMessage { LIMIT_REACHED, NOT_USABLE, PDF_TOO_LARGE }

/** What a form shows about the receipts of its record. */
data class ReceiptsState(
    /** The receipts of a saved record, in the order they were added. */
    val receipts: List<ReceiptItem> = emptyList(),
    /** Addresses of the receipts of a new record, attached when it is saved. */
    val pending: List<String> = emptyList(),
    val message: ReceiptMessage? = null,
    /** AT-07 */
    val noSyncHint: Boolean = false,
    /** AT-08: the receipt that waits for the confirmation of its removal. */
    val removing: UUID? = null,
) {
    val count: Int get() = receipts.size + pending.size
}

/**
 * The receipts of one record, for the form of a booking (MO-05): adding photos and files, keeping them as pending
 * until a new record is saved, the limit, the messages, the hint without a sync folder (AT-07) and the removal after a
 * question (AT-08). [ownerId] is null for a record that is not saved yet.
 */
class ReceiptsModel(
    private val scope: CoroutineScope,
    private val ownerId: UUID?,
    private val max: Int,
    observe: (UUID) -> Flow<List<Attachment>>,
    private val add: suspend (ownerId: UUID, uri: String) -> AddResult,
    private val remove: suspend (attachmentId: UUID) -> Boolean,
    private val files: AttachmentFiles,
    sync: SyncService,
    private val captured: CapturedPhotos,
) {
    private val _state = MutableStateFlow(ReceiptsState())
    val state: StateFlow<ReceiptsState> = _state.asStateFlow()

    init {
        // The photos taken with the camera in the app arrive while the form stays open behind the camera.
        captured.clear()
        scope.launch {
            captured.photos.collect { if (it.isNotEmpty()) addAll(captured.take()) }
        }
        if (ownerId != null) {
            scope.launch {
                combine(observe(ownerId), sync.status) { list, _ -> list }.collect { list ->
                    val present = files.keys()
                    val damaged = files.damagedKeys()
                    val items = list.map { receipt ->
                        ReceiptItem(
                            receipt,
                            if (receipt.fileKey in present) AttachmentFileState.LOADED else if (receipt.fileKey in damaged) AttachmentFileState.DAMAGED else AttachmentFileState.LOADING,
                        )
                    }
                    _state.update { it.copy(receipts = items) }
                }
            }
        }
    }

    /** Adds receipts to a saved record, or keeps them until a new one is saved. */
    fun addAll(uris: List<String>) {
        if (uris.isEmpty()) return
        scope.launch {
            if (ownerId == null) {
                val room = (max - _state.value.count).coerceAtLeast(0)
                _state.update { it.copy(pending = it.pending + uris.take(room), message = if (uris.size > room) ReceiptMessage.LIMIT_REACHED else it.message) }
            } else {
                for (uri in uris) if (!attach(ownerId, uri)) return@launch
            }
        }
    }

    /** The receipts kept for a new record are attached now that it exists. */
    suspend fun attachPending(newOwnerId: UUID) {
        for (uri in _state.value.pending) if (!attach(newOwnerId, uri)) break
        _state.update { it.copy(pending = emptyList()) }
    }

    /** Adds one receipt; false when the rest should not be tried (limit, record gone). */
    private suspend fun attach(owner: UUID, uri: String): Boolean = when (val result = add(owner, uri)) {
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

    fun dismissHint() = _state.update { it.copy(noSyncHint = false) }

    fun requestRemove(receiptId: UUID) = _state.update { it.copy(removing = receiptId) }

    fun dismissRemove() = _state.update { it.copy(removing = null) }

    fun confirmRemove() {
        val receiptId = _state.value.removing ?: return
        scope.launch {
            remove(receiptId)
            _state.update { it.copy(removing = null) }
        }
    }

    /** The content of a receipt's file, for its thumbnail and the full-screen view. */
    suspend fun bytes(fileKey: String): ByteArray? = files.read(fileKey)
}
