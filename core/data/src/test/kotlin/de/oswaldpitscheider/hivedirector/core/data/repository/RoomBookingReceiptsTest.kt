package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// MO-05: the receipts of a booking, up to five, deleted with it.
@RunWith(AndroidJUnit4::class)
class RoomBookingReceiptsTest : DatabaseTest() {

    private val bookings by lazy { RoomBookingRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val attachments by lazy { RoomAttachmentRepository(db, clock, ids, devices) }

    private suspend fun booking(): Booking =
        (bookings.create(BookingInput(BookingType.EXPENSE, LocalDate.of(2026, 6, 10), BookingCategory.MATERIAL, null, 12_000)) as WriteResult.Saved).value

    private fun receipt(bookingId: UUID, n: Int = 1, mime: String = Attachment.MIME_JPEG) = AttachmentInput(
        bookingId = bookingId, kind = AttachmentKind.RECEIPT, hash = n.toString(16).padStart(64, '0'), mimeType = mime, sizeBytes = 1_000,
    )

    @Test
    fun `MO-05 a receipt is saved for a booking and listed in the order it was added`() = runTest {
        val booking = booking()

        val first = (attachments.add(receipt(booking.meta.id, 1)) as WriteResult.Saved).value
        val second = (attachments.add(receipt(booking.meta.id, 2, Attachment.MIME_PDF)) as WriteResult.Saved).value

        assertEquals(listOf(first.meta.id, second.meta.id), attachments.observeBookingReceipts(booking.meta.id).first().map { it.meta.id })
        assertEquals(listOf(0, 1), listOf(first.position, second.position))
        assertEquals(booking.meta.id, first.bookingId)
    }

    @Test
    fun `MO-05 a sixth receipt of a booking is refused`() = runTest {
        val booking = booking()
        (1..5).forEach { assertTrue(attachments.add(receipt(booking.meta.id, it)) is WriteResult.Saved) }

        assertEquals(WriteResult.Rejected(setOf(ValidationError.TOO_MANY_ATTACHMENTS)), attachments.add(receipt(booking.meta.id, 6)))
        assertEquals(5, attachments.observeBookingReceipts(booking.meta.id).first().size)
    }

    @Test
    fun `MO-05 a receipt of a booking that is not there is not saved`() = runTest {
        assertEquals(WriteResult.NotFound, attachments.add(receipt(UUID(0, 999))))
    }

    @Test
    fun `MO-05 the limit counts per booking`() = runTest {
        val first = booking()
        val second = booking()
        (1..5).forEach { attachments.add(receipt(first.meta.id, it)) }

        assertTrue(attachments.add(receipt(second.meta.id, 9)) is WriteResult.Saved)
    }

    @Test
    fun `MO-05 deleting the booking deletes its receipts with the same time, and they are hidden`() = runTest {
        val booking = booking()
        val kept = booking()
        attachments.add(receipt(booking.meta.id, 1))
        attachments.add(receipt(kept.meta.id, 2))
        later()

        bookings.delete(booking.meta.id)

        assertEquals(emptyList<Attachment>(), attachments.observeBookingReceipts(booking.meta.id).first())
        assertEquals(1, attachments.observeBookingReceipts(kept.meta.id).first().size)
        val rows = db.attachmentDao().allIncludingDeleted()
        val deleted = rows.filter { it.bookingId == booking.meta.id }
        assertEquals(1, deleted.size)
        assertEquals(setOf(db.bookingDao().observeLiveById(booking.meta.id).first()?.meta?.deletedAt).size, 1)
        val bookingDeletedAt = db.syncDao().allBookings().first { it.meta.id == booking.meta.id }.meta.deletedAt
        assertEquals(bookingDeletedAt, deleted.single().meta.deletedAt)
        assertNull(rows.first { it.bookingId == kept.meta.id }.meta.deletedAt)
        assertEquals(1, attachments.observeAllLive().first().size)
    }

    @Test
    fun `MO-05 a receipt is deleted on its own`() = runTest {
        val booking = booking()
        val saved = (attachments.add(receipt(booking.meta.id, 1)) as WriteResult.Saved).value

        assertTrue(attachments.delete(saved.meta.id) is WriteResult.Saved)

        assertEquals(emptyList<Attachment>(), attachments.observeBookingReceipts(booking.meta.id).first())
    }
}
