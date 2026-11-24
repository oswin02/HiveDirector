package de.oswaldpitscheider.hivedirector.feature.register

import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentMessage
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentAdder
import de.oswaldpitscheider.hivedirector.core.testing.FakeMedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncService
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// TR-01, TR-02, TR-07, AT-07: the form of a medicine purchase with its receipts.
class PurchaseEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val purchases = FakeMedicinePurchaseRepository()
    private val adder = FakeAttachmentAdder()
    private val sync = FakeSyncService()
    private val captured = CapturedPhotos()

    private fun editOf(id: UUID? = null) = PurchaseEditViewModel(id, purchases, adder, adder.repository, adder.files, sync, captured, TEST_CLOCK, TEST_ZONE)

    private fun PurchaseEditViewModel.change(block: PurchaseForm.() -> PurchaseForm) = update(state.value.form.block())

    private fun existing(): MedicinePurchase =
        MedicinePurchase(testMeta(), "Oxalsäure", batchNumber = "B-17", purchasedOn = TODAY).also { purchases.purchases.value = listOf(it) }

    private fun uris(count: Int, prefix: String = "content://receipt/") = (1..count).map { "$prefix$it" }

    @Test
    fun `TR-01 a new purchase starts with today and is saved with product and date`() {
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.date)

        edit.change { copy(product = "Oxalsäure 3,5 %", batchNumber = "B-17", supplier = "Huber") }
        edit.save()

        assertTrue(edit.state.value.closed)
        val saved = purchases.purchases.value.single()
        assertEquals(listOf("Oxalsäure 3,5 %", "B-17", "Huber"), listOf(saved.product, saved.batchNumber, saved.supplier))
    }

    @Test
    fun `TR-01 a missing product shows an error and saves nothing`() {
        val edit = editOf()

        edit.save()

        assertEquals(ValidationError.PRODUCT_MISSING, edit.state.value.errors[PurchaseField.PRODUCT])
        assertFalse(edit.state.value.closed)
        assertTrue(purchases.purchases.value.isEmpty())
    }

    @Test
    fun `TR-01 a purchase is opened with its values and can be changed`() {
        val purchase = existing()
        val edit = editOf(purchase.meta.id)
        assertEquals(listOf("Oxalsäure", "B-17"), listOf(edit.state.value.form.product, edit.state.value.form.batchNumber))

        edit.change { copy(quantity = "2 × 1 l") }
        edit.save()

        assertEquals("2 × 1 l", purchases.purchases.value.single().quantity)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `TR-07 deleting asks first and then removes the purchase`() {
        val purchase = existing()
        val edit = editOf(purchase.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.dismissDelete()
        assertTrue(purchases.purchases.value.isNotEmpty())

        edit.requestDelete()
        edit.confirmDelete()

        assertTrue(purchases.purchases.value.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `TR-02 receipts are added to a saved purchase`() {
        val purchase = existing()
        val edit = editOf(purchase.meta.id)

        edit.receipts.add(uris(2))

        assertEquals(uris(2), adder.added)
        assertEquals(listOf(AttachmentKind.RECEIPT, AttachmentKind.RECEIPT), adder.repository.attachments.value.map { it.kind })
        assertTrue(edit.receipts.state.value.items.all { it.file == AttachmentFileState.LOADED })
    }

    @Test
    fun `TR-02 a sixth receipt is refused with a message`() {
        val purchase = existing()
        val edit = editOf(purchase.meta.id)
        edit.receipts.add(uris(5))

        edit.receipts.add(uris(1, "content://more/"))

        assertEquals(5, edit.receipts.state.value.items.size)
        assertEquals(AttachmentMessage.LIMIT_REACHED, edit.receipts.state.value.message)
        edit.receipts.messageShown()
        assertNull(edit.receipts.state.value.message)
    }

    @Test
    fun `TR-02 receipts of a new purchase are kept as pending and attached when it is saved`() {
        val edit = editOf()
        edit.change { copy(product = "Oxalsäure") }

        edit.receipts.add(uris(2))
        assertEquals(uris(2), edit.receipts.state.value.pending)
        assertTrue(adder.added.isEmpty())
        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(uris(2), adder.added)
        assertEquals(setOf(purchases.purchases.value.single().meta.id), adder.repository.attachments.value.mapNotNull { it.purchaseId }.toSet())
    }

    @Test
    fun `TR-02 more than 5 pending receipts are refused and a pending one can be taken away`() {
        val edit = editOf()

        edit.receipts.add(uris(4))
        edit.receipts.add(uris(3, "content://more/"))
        assertEquals(5, edit.receipts.state.value.pending.size)
        assertEquals(AttachmentMessage.LIMIT_REACHED, edit.receipts.state.value.message)

        edit.receipts.removePending(uris(4).first())
        assertEquals(4, edit.receipts.state.value.pending.size)
    }

    @Test
    fun `TR-02 the photos of the camera in the app are taken over as receipts`() {
        val edit = editOf()

        captured.add("file:///cache/photos/1.jpg")

        assertEquals(listOf("file:///cache/photos/1.jpg"), edit.receipts.state.value.pending)
        assertTrue(captured.photos.value.isEmpty())
    }

    @Test
    fun `TR-02 a file that cannot be used gives a message and nothing is stored`() {
        val purchase = existing()
        val edit = editOf(purchase.meta.id)
        adder.failure = ImportError.UNSUPPORTED_TYPE

        edit.receipts.add(uris(1))

        assertEquals(AttachmentMessage.NOT_USABLE, edit.receipts.state.value.message)
        assertTrue(edit.receipts.state.value.items.isEmpty())
    }

    @Test
    fun `TR-02 a PDF that is too large says so`() {
        val purchase = existing()
        val edit = editOf(purchase.meta.id)
        adder.failure = ImportError.PDF_TOO_LARGE

        edit.receipts.add(uris(1))

        assertEquals(AttachmentMessage.PDF_TOO_LARGE, edit.receipts.state.value.message)
    }

    @Test
    fun `AT-07 the hint comes with the first receipt, and a new purchase closes only after it was read`() {
        val edit = editOf()
        edit.change { copy(product = "Oxalsäure") }
        adder.hintPending = true
        edit.receipts.add(uris(1))

        edit.save()

        assertTrue(edit.receipts.state.value.noSyncHint)
        assertFalse(edit.state.value.closed)
        edit.dismissHint()
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `AT-05 AT-06 a receipt whose file has not arrived shows as loading, a damaged one as damaged`() {
        val purchase = existing()
        val edit = editOf(purchase.meta.id)
        edit.receipts.add(uris(2))
        val (first, second) = edit.receipts.state.value.items.map { it.attachment.fileKey }
        runBlocking {
            adder.files.delete(first)
            adder.files.delete(second)
            adder.files.markDamaged(second)
        }

        sync.status.value = SyncStatus.Running
        sync.status.value = SyncStatus.Idle

        assertEquals(listOf(AttachmentFileState.LOADING, AttachmentFileState.DAMAGED), edit.receipts.state.value.items.map { it.file })
    }

    @Test
    fun `AT-08 a receipt is removed only after the confirmation`() {
        val purchase = existing()
        val edit = editOf(purchase.meta.id)
        edit.receipts.add(uris(2))
        val first = edit.receipts.state.value.items.first().attachment.meta.id

        edit.receipts.requestRemove(first)
        edit.receipts.dismissRemove()
        assertEquals(2, edit.receipts.state.value.items.size)

        edit.receipts.requestRemove(first)
        edit.receipts.confirmRemove()

        assertEquals(1, edit.receipts.state.value.items.size)
        assertNull(edit.receipts.state.value.removing)
        assertFalse(first in edit.receipts.state.value.items.map { it.attachment.meta.id })
    }
}
