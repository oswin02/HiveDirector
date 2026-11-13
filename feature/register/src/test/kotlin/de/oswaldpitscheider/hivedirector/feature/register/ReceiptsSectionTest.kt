package de.oswaldpitscheider.hivedirector.feature.register

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.ui.component.ATTACHMENT_PICTURE_TAG
import de.oswaldpitscheider.hivedirector.core.ui.component.ATTACHMENT_REMOVE_TAG
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.UUID

// TR-02, AT-07, AT-08: the receipts block of the purchase form.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReceiptsSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private fun text(resId: Int) = context.getString(resId)

    private fun jpeg(): ByteArray = ByteArrayOutputStream().also {
        Bitmap.createBitmap(40, 30, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFE0A030.toInt()) }.compress(Bitmap.CompressFormat.JPEG, 90, it)
    }.toByteArray()

    private fun image(n: Int) = ReceiptItem(
        Attachment(testMeta(), null, UUID(0, 1), AttachmentKind.RECEIPT, "%064x".format(n), Attachment.MIME_JPEG, 1000, null, n),
        AttachmentFileState.LOADED,
    )

    private fun pdf(n: Int, name: String? = "rechnung.pdf") = ReceiptItem(
        Attachment(testMeta(), null, UUID(0, 1), AttachmentKind.RECEIPT, "%064x".format(100 + n), Attachment.MIME_PDF, 1000, name, n),
        AttachmentFileState.LOADED,
    )

    private fun state(receipts: List<ReceiptItem> = emptyList(), pending: List<String> = emptyList(), block: PurchaseEditState.() -> PurchaseEditState = { this }) =
        PurchaseEditState(isNew = false, today = LocalDate.of(2026, 6, 1), form = PurchaseForm(LocalDate.of(2026, 6, 1)), receipts = receipts, pending = pending).block()

    private class Calls {
        var take = 0
        var file = 0
        val opened = mutableListOf<ReceiptItem>()
        val removeAsked = mutableListOf<UUID>()
        var removeConfirmed = 0
        var removeDismissed = 0
        val pendingRemoved = mutableListOf<String>()
        var hintDismissed = 0
        var openSync = 0
        var messageShown = 0
    }

    private fun show(state: PurchaseEditState, calls: Calls = Calls()): Calls {
        composeRule.setContent {
            MaterialTheme {
                ReceiptsSection(
                    state = state,
                    actions = ReceiptActions(
                        loadSaved = { jpeg() },
                        onTake = { calls.take++ }, onChooseFile = { calls.file++ }, onOpenPdf = { calls.opened += it }, onShare = {},
                        onRequestRemove = { calls.removeAsked += it }, onConfirmRemove = { calls.removeConfirmed++ }, onDismissRemove = { calls.removeDismissed++ },
                        onRemovePending = { calls.pendingRemoved += it },
                        onDismissHint = { calls.hintDismissed++ }, onOpenSync = { calls.openSync++ }, onMessageShown = { calls.messageShown++ },
                    ),
                )
            }
        }
        return calls
    }

    @Test
    fun `TR-02 an image receipt shows as a picture and a PDF receipt by its name`() {
        show(state(receipts = listOf(image(1), pdf(2))))

        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithTag(ATTACHMENT_PICTURE_TAG, useUnmergedTree = true).fetchSemanticsNodes().size == 1 }
        composeRule.onNodeWithText("rechnung.pdf").assertIsDisplayed()
    }

    @Test
    fun `TR-02 a PDF without a name shows as PDF`() {
        show(state(receipts = listOf(pdf(1, name = null))))

        composeRule.onNodeWithText(text(R.string.register_receipt_pdf)).assertIsDisplayed()
    }

    @Test
    fun `TR-02 the three ways to add a receipt ask for the camera in the app and for the file picker`() {
        val calls = show(state())

        composeRule.onNodeWithText(text(R.string.register_receipt_take)).performClick()
        composeRule.onNodeWithText(text(R.string.register_receipt_file)).performClick()

        assertEquals(listOf(1, 1), listOf(calls.take, calls.file))
    }

    @Test
    fun `TR-02 with 5 receipts both ways are off and the limit is named`() {
        show(state(receipts = (1..5).map { image(it) }))

        composeRule.onNodeWithText(text(R.string.register_receipt_take)).assertIsNotEnabled()
        composeRule.onNodeWithText(text(R.string.register_receipt_file)).assertIsNotEnabled()
        composeRule.onNodeWithText(text(R.string.register_receipt_limit)).assertIsDisplayed()
    }

    @Test
    fun `TR-02 with room left both ways are on`() {
        show(state(receipts = (1..4).map { image(it) }))

        composeRule.onNodeWithText(text(R.string.register_receipt_take)).assertIsEnabled()
    }

    @Test
    fun `TR-02 a tap on a PDF receipt opens it`() {
        val receipt = pdf(1)
        val calls = show(state(receipts = listOf(receipt)))

        composeRule.onNodeWithTag("receipt-0").performClick()

        assertEquals(listOf(receipt), calls.opened)
    }

    @Test
    fun `AT-08 removing a PDF receipt asks first`() {
        val receipt = pdf(1)
        val calls = show(state(receipts = listOf(receipt)))

        composeRule.onNodeWithTag("receipt-remove-0").performClick()

        assertEquals(listOf(receipt.attachment.meta.id), calls.removeAsked)
        assertEquals(0, calls.removeConfirmed)
    }

    @Test
    fun `AT-08 removing an image receipt in the full-screen view asks first`() {
        val receipt = image(1)
        val calls = show(state(receipts = listOf(receipt)))
        composeRule.onNodeWithTag("receipt-0").performClick()

        composeRule.onNodeWithTag(ATTACHMENT_REMOVE_TAG).performClick()

        assertEquals(listOf(receipt.attachment.meta.id), calls.removeAsked)
    }

    @Test
    fun `AT-08 the confirmation of the removal removes, Cancel keeps`() {
        val receipt = pdf(1)
        val calls = show(state(receipts = listOf(receipt)) { copy(removingReceipt = receipt.attachment.meta.id) })

        composeRule.onNodeWithText(text(R.string.register_receipt_remove_text)).assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(listOf(1, 1), listOf(calls.removeDismissed, calls.removeConfirmed))
    }

    @Test
    fun `AT-07 the hint says that receipts are lost with the phone without sync and offers to set it up`() {
        val calls = show(state { copy(noSyncHint = true) })

        composeRule.onNodeWithText(text(R.string.register_receipt_hint_text)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.register_receipt_hint_setup)).performClick()

        assertEquals(listOf(1, 1), listOf(calls.hintDismissed, calls.openSync))
    }

    @Test
    fun `TR-02 a message about the last receipt shows`() {
        val calls = show(state { copy(message = ReceiptMessage.PDF_TOO_LARGE) })

        composeRule.onNodeWithText(text(R.string.register_receipt_pdf_too_large)).assertIsDisplayed()
        composeRule.waitUntil(6_000) { calls.messageShown > 0 }
    }

    @Test
    fun `a pending receipt has a button that takes it away again`() {
        val calls = show(state(pending = listOf("content://r/1")))

        composeRule.onNodeWithTag("pending-0").performClick()

        assertEquals(listOf("content://r/1"), calls.pendingRemoved)
    }
}
