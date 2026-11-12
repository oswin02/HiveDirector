package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.MedicinePurchaseInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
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

// TR-01, TR-03, TR-07: medicine purchases in the database.
@RunWith(AndroidJUnit4::class)
class RoomMedicinePurchaseRepositoryTest : DatabaseTest() {

    private val purchases by lazy { RoomMedicinePurchaseRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val attachments by lazy { RoomAttachmentRepository(db, clock, ids, devices) }
    private val treatments by lazy { RoomTreatmentRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private val today = LocalDate.of(2026, 6, 15)

    private suspend fun create(product: String, date: LocalDate = today): MedicinePurchase =
        (purchases.create(MedicinePurchaseInput(product = product, purchasedOn = date)) as WriteResult.Saved).value

    @Test
    fun `TR-01 a purchase is saved and the list shows the newest first`() = runTest {
        create("Alt", today.minusDays(10))
        create("Neu", today)
        create("Mitte", today.minusDays(3))

        assertEquals(listOf("Neu", "Mitte", "Alt"), purchases.observeAll().first().map { it.product })
    }

    @Test
    fun `TR-01 invalid input is rejected`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.PRODUCT_MISSING)), purchases.create(MedicinePurchaseInput(product = "", purchasedOn = today)))
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)),
            purchases.create(MedicinePurchaseInput(product = "X", purchasedOn = today.plusDays(1))),
        )
    }

    @Test
    fun `TR-01 a purchase can be changed, its version rises`() = runTest {
        val purchase = create("Oxalsäure")
        later()

        val changed = (purchases.update(purchase.meta.id, MedicinePurchaseInput(product = "Oxalsäure", purchasedOn = today, batchNumber = "B-17")) as WriteResult.Saved).value

        assertEquals(listOf(2, "B-17"), listOf(changed.meta.version, changed.batchNumber))
        assertEquals("B-17", purchases.observe(purchase.meta.id).first()?.batchNumber)
        assertEquals(WriteResult.NotFound, purchases.update(java.util.UUID.randomUUID(), MedicinePurchaseInput(product = "X", purchasedOn = today)))
    }

    @Test
    fun `TR-07 AT-09 deleting a purchase deletes its receipts with it and keeps the treatments, which show no purchase`() = runTest {
        val purchase = create("Oxalsäure")
        val receipt = AttachmentInput(purchaseId = purchase.meta.id, kind = AttachmentKind.RECEIPT, hash = "a".repeat(64), mimeType = Attachment.MIME_PDF, sizeBytes = 10)
        attachments.add(receipt)
        val colony = (colonies.create(ColonyInput("Linde"), null) as WriteResult.Saved).value
        val treatment = (treatments.create(TreatmentInput(colony.meta.id, today, product = "Oxalsäure", withdrawalDays = 0, purchaseId = purchase.meta.id)) as WriteResult.Saved).value
        later()

        assertEquals(WriteResult.Saved(Unit), purchases.delete(purchase.meta.id))

        assertNull(purchases.observe(purchase.meta.id).first())
        assertTrue(attachments.observeReceipts(purchase.meta.id).first().isEmpty())
        assertEquals(now, db.attachmentDao().allIncludingDeleted().single().meta.deletedAt)
        assertEquals(treatment.meta.id, treatments.observe(treatment.meta.id).first()?.meta?.id)
        assertEquals(WriteResult.NotFound, purchases.delete(purchase.meta.id))
    }
}
