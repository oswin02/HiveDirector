package de.oswaldpitscheider.hivedirector.core.ui.attachment

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.attachment.AddResult
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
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

/** A saved attachment with the state of its file (AT-05, AT-06). */
data class AttachmentItem(val attachment: Attachment, val file: AttachmentFileState)

/** AT-03: why the last file was not added. */
enum class AttachmentMessage { LIMIT_REACHED, NOT_USABLE, PDF_TOO_LARGE }

/** What the attachment block of a form shows: the saved attachments, the files kept for a new record, a message, the AT-07 hint. */
data class AttachmentBlockState(
    val items: List<AttachmentItem> = emptyList(),
    /** Addresses of the files of a record that is not saved yet; attached when it is saved. */
    val pending: List<String> = emptyList(),
    val message: AttachmentMessage? = null,
    /** AT-07 */
    val noSyncHint: Boolean = false,
    /** AT-08: the attachment that waits for the confirmation of its removal. */
    val removing: UUID? = null,
) {
    val count: Int get() = items.size + pending.size
}

/**
 * The logic of the attachment block of a form (AT-01 to AT-08): the files of a record that is saved, or kept until it is, the
 * limit, the question before one is removed and the hint about the loss without a sync folder. A ViewModel creates one with its
 * own scope, tells it the owner with [owner] and attaches the pending files with [attachPending] when a new record is saved.
 * Photos from the camera arrive through [captured] while the form stays open behind the camera.
 */
class AttachmentBlockController(
    private val kind: AttachmentKind,
    val limit: Int,
    private val scope: CoroutineScope,
    private val adder: AttachmentAdder,
    private val files: AttachmentFiles,
    private val sync: SyncService,
    captured: CapturedPhotos,
    /** How one file is added to the record; the receipts of a booking live in the business file and have their own way. */
    private val addFile: suspend (ownerId: UUID, uri: String) -> AddResult = { id, uri -> adder.add(kind, id, uri) },
    private val observeSaved: (UUID) -> Flow<List<Attachment>>,
) {
    private val _state = MutableStateFlow(AttachmentBlockState())
    val state: StateFlow<AttachmentBlockState> = _state.asStateFlow()

    private var ownerId: UUID? = null
    private val reloaded = MutableStateFlow(0)
    private val loading = MutableStateFlow<Set<UUID>>(emptySet())

    init {
        captured.clear()
        scope.launch { captured.photos.collect { if (it.isNotEmpty()) add(captured.take()) } }
    }

    /** The saved record the files belong to; null for a record that is not saved yet. */
    fun owner(id: UUID?) {
        ownerId = id
        if (id == null) return
        scope.launch {
            combine(observeSaved(id), sync.status, reloaded, loading) { list, _, _, busy -> list to busy }.collect { (list, busy) ->
                val present = files.keys()
                val damaged = files.damagedKeys()
                val items = list.map { attachment ->
                    AttachmentItem(
                        attachment,
                        when (attachment.fileKey) {
                            in present -> AttachmentFileState.LOADED
                            in damaged -> AttachmentFileState.DAMAGED
                            else -> when {
                                attachment.meta.id in busy -> AttachmentFileState.LOADING
                                sync.loadsOnRequest(attachment) -> AttachmentFileState.ON_REQUEST
                                else -> AttachmentFileState.LOADING
                            }
                        },
                    )
                }
                _state.update { it.copy(items = items) }
            }
        }
    }

    /** Adds files to the saved record, or keeps them until a new one is saved. */
    fun add(uris: List<String>) {
        if (uris.isEmpty()) return
        scope.launch {
            val id = ownerId
            if (id == null) {
                val room = (limit - _state.value.count).coerceAtLeast(0)
                _state.update { it.copy(pending = it.pending + uris.take(room), message = if (uris.size > room) AttachmentMessage.LIMIT_REACHED else it.message) }
            } else {
                for (uri in uris) if (!attach(id, uri)) break
            }
        }
    }

    /** The record was saved: attaches what was kept for it and shows the saved attachments from now on. */
    suspend fun attachPending(id: UUID) {
        for (uri in _state.value.pending) if (!attach(id, uri)) break
        _state.update { it.copy(pending = emptyList()) }
        owner(id)
    }

    /** One file; false when the rest should not be tried (limit, owner gone). */
    private suspend fun attach(id: UUID, uri: String): Boolean = when (val result = addFile(id, uri)) {
        is AddResult.Added -> {
            if (result.noSyncHint) _state.update { it.copy(noSyncHint = true) }
            true
        }
        is AddResult.NotImported -> {
            val message = if (result.error == ImportError.PDF_TOO_LARGE) AttachmentMessage.PDF_TOO_LARGE else AttachmentMessage.NOT_USABLE
            _state.update { it.copy(message = message) }
            true
        }
        is AddResult.Rejected -> {
            _state.update { it.copy(message = AttachmentMessage.LIMIT_REACHED) }
            false
        }
        AddResult.OwnerNotFound -> false
    }

    fun removePending(uri: String) = _state.update { it.copy(pending = it.pending - uri) }

    fun messageShown() = _state.update { it.copy(message = null) }

    fun dismissHint() = _state.update { it.copy(noSyncHint = false) }

    fun requestRemove(id: UUID) = _state.update { it.copy(removing = id) }

    fun dismissRemove() = _state.update { it.copy(removing = null) }

    fun confirmRemove() {
        val id = _state.value.removing ?: return
        scope.launch {
            adder.remove(id)
            _state.update { it.copy(removing = null) }
        }
    }

    /** AT-14: a tap on an attachment outside the loading period loads its file; it stays on request when that fails. */
    fun load(attachment: Attachment) {
        if (attachment.meta.id in loading.value) return
        loading.update { it + attachment.meta.id }
        scope.launch {
            sync.loadAttachment(attachment)
            loading.update { it - attachment.meta.id }
            reloaded.update { it + 1 }
        }
    }

    /** The content of a saved file, for its thumbnail and the full-screen view. */
    suspend fun bytes(fileKey: String): ByteArray? = files.read(fileKey)
}
