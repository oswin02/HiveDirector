package de.oswaldpitscheider.hivedirector.core.model.attachment

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.util.UUID

sealed interface AddResult {
    /** [noSyncHint] is true once, for the first attachment without a sync folder (AT-07). */
    data class Added(val attachment: Attachment, val noSyncHint: Boolean) : AddResult

    /** The file could not be used (AT-03). */
    data class NotImported(val error: ImportError) : AddResult

    /** A limit or a rule (PH-01, TR-02). */
    data class Rejected(val errors: Set<ValidationError>) : AddResult

    /** The inspection or purchase is gone. */
    data object OwnerNotFound : AddResult
}

/** Adds a photo to an inspection or a receipt to a purchase from a file the beekeeper took or chose (PH-01, TR-02). */
interface AttachmentAdder {
    suspend fun add(kind: AttachmentKind, ownerId: UUID, uri: String): AddResult

    /** MO-05: adds a receipt to a booking from a file the beekeeper took or chose; at most five per booking. */
    suspend fun addBookingReceipt(bookingId: UUID, uri: String): AddResult

    /**
     * AT-08: removes the attachment. Without a sync folder its file goes at once when no other live attachment uses it; with
     * one, a sync run removes it later, because the deletion must reach the other phones first. False when it is gone.
     */
    suspend fun remove(id: UUID): Boolean
}
