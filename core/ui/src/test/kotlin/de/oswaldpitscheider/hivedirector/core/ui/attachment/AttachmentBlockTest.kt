package de.oswaldpitscheider.hivedirector.core.ui.attachment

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
import de.oswaldpitscheider.hivedirector.core.ui.R
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.ui.component.ATTACHMENT_PICTURE_TAG
import de.oswaldpitscheider.hivedirector.core.ui.component.ATTACHMENT_REMOVE_TAG
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.util.UUID

// AT-01 to AT-08: the attachment block of a form (TR-02, MO-05, KO-05 show receipts and papers in it).
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AttachmentBlockTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private fun text(resId: Int) = context.getString(resId)

    private fun jpeg(): ByteArray = ByteArrayOutputStream().also {
        Bitmap.createBitmap(40, 30, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFE0A030.toInt()) }.compress(Bitmap.CompressFormat.JPEG, 90, it)
    }.toByteArray()

    private fun image(n: Int) = AttachmentItem(
        Attachment(testMeta(), null, UUID(0, 1), AttachmentKind.RECEIPT, "%064x".format(n), Attachment.MIME_JPEG, 1000, null, n),
        AttachmentFileState.LOADED,
    )

    private fun pdf(n: Int, name: String? = "rechnung.pdf") = AttachmentItem(
        Attachment(testMeta(), null, UUID(0, 1), AttachmentKind.RECEIPT, "%064x".format(100 + n), Attachment.MIME_PDF, 1000, name, n),
        AttachmentFileState.LOADED,
    )

    private fun state(items: List<AttachmentItem> = emptyList(), pending: List<String> = emptyList(), block: AttachmentBlockState.() -> AttachmentBlockState = { this }) =
        AttachmentBlockState(items = items, pending = pending).block()

    private class Calls {
        var take = 0
        var file = 0
        val opened = mutableListOf<AttachmentItem>()
        val removeAsked = mutableListOf<UUID>()
        var removeConfirmed = 0
        var removeDismissed = 0
        val pendingRemoved = mutableListOf<String>()
        var hintDismissed = 0
        var openSync = 0
        var messageShown = 0
    }

    private fun show(state: AttachmentBlockState, calls: Calls = Calls(), loadPending: (suspend (String) -> ByteArray?)? = null, chooseLabel: String? = null, notUsable: String? = null): Calls {
        composeRule.setContent {
            MaterialTheme {
                AttachmentBlock(
                    state = state,
                    limit = 5,
                    texts = AttachmentBlockTexts(title = "Files", limit = LIMIT_TEXT, removeText = REMOVE_TEXT, chooseLabel = chooseLabel, notUsable = notUsable),
                    actions = AttachmentBlockActions(
                        loadSaved = { jpeg() }, loadPending = loadPending,
                        onTake = { calls.take++ }, onChooseFile = { calls.file++ }, onOpenPdf = { calls.opened += AttachmentItem(it, AttachmentFileState.LOADED) }, onShare = {},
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
    fun `AT-01 an image receipt shows as a picture and a PDF receipt by its name`() {
        show(state(items = listOf(image(1), pdf(2))))

        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithTag(ATTACHMENT_PICTURE_TAG, useUnmergedTree = true).fetchSemanticsNodes().size == 1 }
        composeRule.onNodeWithText("rechnung.pdf").assertIsDisplayed()
    }

    @Test
    fun `AT-01 a PDF without a name shows as PDF`() {
        show(state(items = listOf(pdf(1, name = null))))

        composeRule.onNodeWithText(text(R.string.core_ui_attachment_pdf)).assertIsDisplayed()
    }

    @Test
    fun `AT-01 the three ways to add a receipt ask for the camera in the app and for the file picker`() {
        val calls = show(state())

        composeRule.onNodeWithText(text(R.string.core_ui_attachment_take)).performClick()
        composeRule.onNodeWithText(text(R.string.core_ui_attachment_file)).performClick()

        assertEquals(listOf(1, 1), listOf(calls.take, calls.file))
    }

    @Test
    fun `AT-01 with 5 receipts both ways are off and the limit is named`() {
        show(state(items = (1..5).map { image(it) }))

        composeRule.onNodeWithText(text(R.string.core_ui_attachment_take)).assertIsNotEnabled()
        composeRule.onNodeWithText(text(R.string.core_ui_attachment_file)).assertIsNotEnabled()
        composeRule.onNodeWithText(LIMIT_TEXT).assertIsDisplayed()
    }

    @Test
    fun `AT-01 with room left both ways are on`() {
        show(state(items = (1..4).map { image(it) }))

        composeRule.onNodeWithText(text(R.string.core_ui_attachment_take)).assertIsEnabled()
    }

    @Test
    fun `AT-01 a tap on a PDF receipt opens it`() {
        val receipt = pdf(1)
        val calls = show(state(items = listOf(receipt)))

        composeRule.onNodeWithTag("attachment-0").performClick()

        assertEquals(listOf(receipt), calls.opened)
    }

    @Test
    fun `AT-08 removing a PDF receipt asks first`() {
        val receipt = pdf(1)
        val calls = show(state(items = listOf(receipt)))

        composeRule.onNodeWithTag("attachment-remove-0").performClick()

        assertEquals(listOf(receipt.attachment.meta.id), calls.removeAsked)
        assertEquals(0, calls.removeConfirmed)
    }

    @Test
    fun `AT-08 removing an image receipt in the full-screen view asks first`() {
        val receipt = image(1)
        val calls = show(state(items = listOf(receipt)))
        composeRule.onNodeWithTag("attachment-0").performClick()

        composeRule.onNodeWithTag(ATTACHMENT_REMOVE_TAG).performClick()

        assertEquals(listOf(receipt.attachment.meta.id), calls.removeAsked)
    }

    @Test
    fun `AT-08 the confirmation of the removal removes, Cancel keeps`() {
        val receipt = pdf(1)
        val calls = show(state(items = listOf(receipt)) { copy(removing = receipt.attachment.meta.id) })

        composeRule.onNodeWithText(REMOVE_TEXT).assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(listOf(1, 1), listOf(calls.removeDismissed, calls.removeConfirmed))
    }

    @Test
    fun `AT-07 the hint says that receipts are lost with the phone without sync and offers to set it up`() {
        val calls = show(state { copy(noSyncHint = true) })

        composeRule.onNodeWithText(text(R.string.core_ui_attachment_hint_text)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.core_ui_attachment_hint_setup)).performClick()

        assertEquals(listOf(1, 1), listOf(calls.hintDismissed, calls.openSync))
    }

    @Test
    fun `AT-03 a message about the last receipt shows`() {
        val calls = show(state { copy(message = AttachmentMessage.PDF_TOO_LARGE) })

        composeRule.onNodeWithText(text(R.string.core_ui_attachment_pdf_too_large)).assertIsDisplayed()
        composeRule.waitUntil(6_000) { calls.messageShown > 0 }
    }

    @Test
    fun `a pending receipt has a button that takes it away again`() {
        val calls = show(state(pending = listOf("content://r/1")))

        composeRule.onNodeWithTag("pending-0").performClick()

        assertEquals(listOf("content://r/1"), calls.pendingRemoved)
    }

    @Test
    fun `PH-01 with a way to load pending files they show as small pictures`() {
        show(state(pending = listOf("content://p/1", "content://p/2")), loadPending = { jpeg() })

        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithTag(ATTACHMENT_PICTURE_TAG, useUnmergedTree = true).fetchSemanticsNodes().size == 2 }
        composeRule.onNodeWithTag("pending-1").performClick()
    }

    @Test
    fun `PH-01 a pending picture has a button that takes it away again`() {
        val calls = show(state(pending = listOf("content://p/1")), loadPending = { jpeg() })

        composeRule.onNodeWithTag("pending-0").performClick()

        assertEquals(listOf("content://p/1"), calls.pendingRemoved)
    }

    @Test
    fun `PH-01 the button to choose a file can have its own words`() {
        val calls = show(state(), chooseLabel = "From the gallery")

        composeRule.onNodeWithText("From the gallery").performClick()

        assertEquals(1, calls.file)
    }

    @Test
    fun `PH-01 where only pictures are added the message about an unusable file can say so`() {
        show(state { copy(message = AttachmentMessage.NOT_USABLE) }, notUsable = "Not a photo.")

        composeRule.onNodeWithText("Not a photo.").assertIsDisplayed()
    }

    @Test
    fun `PH-02 a tap on a small picture opens it full screen`() {
        show(state(listOf(image(1), image(2))))

        composeRule.onNodeWithTag("attachment-1").performClick()

        composeRule.onNodeWithText("2 / 2").assertIsDisplayed()
    }

    private companion object {
        const val LIMIT_TEXT = "At most 5 files."
        const val REMOVE_TEXT = "The file is removed."
    }
}
