package de.oswaldpitscheider.hivedirector.core.ui.component

import android.graphics.Bitmap
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

// PH-02, PH-03, AT-05, AT-06: how a photo is shown.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AttachmentImageTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun jpeg(width: Int = 40, height: Int = 30): ByteArray =
        ByteArrayOutputStream().also { out ->
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFE0A030.toInt()) }.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }.toByteArray()

    @Test
    fun `PH-02 a photo whose file is here is shown as a picture`() {
        composeRule.setContent { MaterialTheme { AttachmentImage(AttachmentFileState.LOADED, load = { jpeg() }, maxSidePx = 200) } }

        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithTagCount(ATTACHMENT_PICTURE_TAG) == 1 }
        composeRule.onNodeWithTag(ATTACHMENT_PICTURE_TAG).assertIsDisplayed()
    }

    @Test
    fun `AT-05 a photo whose file has not arrived shows Loading`() {
        composeRule.setContent { MaterialTheme { AttachmentImage(AttachmentFileState.LOADING, load = { null }, maxSidePx = 200) } }

        composeRule.onNodeWithText("Loading").assertIsDisplayed()
    }

    @Test
    fun `AT-06 a damaged file shows Attachment damaged`() {
        composeRule.setContent { MaterialTheme { AttachmentImage(AttachmentFileState.DAMAGED, load = { null }, maxSidePx = 200) } }

        composeRule.onNodeWithText("Attachment damaged").assertIsDisplayed()
    }

    @Test
    fun `AT-06 bytes that are no picture show Attachment damaged`() {
        composeRule.setContent { MaterialTheme { AttachmentImage(AttachmentFileState.LOADED, load = { byteArrayOf(1, 2, 3) }, maxSidePx = 200) } }

        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithTagCount(ATTACHMENT_DAMAGED_TAG) == 1 }
    }

    private fun items(n: Int) = (1..n).map { ViewerItem(key = it, state = AttachmentFileState.LOADED, load = { jpeg() }) }

    @Test
    fun `PH-02 the viewer opens on the tapped photo and swiping goes to the next`() {
        composeRule.setContent { MaterialTheme { AttachmentViewer(items(3), startIndex = 1, onClose = {}, onShare = {}, onRemove = {}) } }

        composeRule.onNodeWithText("2 / 3").assertIsDisplayed()

        composeRule.onNodeWithTag(ATTACHMENT_PAGER_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("3 / 3").assertIsDisplayed()
    }

    @Test
    fun `PH-03 share and remove act on the photo that is shown, and close closes`() {
        val shared = mutableListOf<Int>()
        val removed = mutableListOf<Int>()
        var closed = 0
        composeRule.setContent {
            MaterialTheme { AttachmentViewer(items(3), startIndex = 2, onClose = { closed++ }, onShare = { shared += it }, onRemove = { removed += it }) }
        }

        composeRule.onNodeWithTag(ATTACHMENT_SHARE_TAG).performClick()
        composeRule.onNodeWithTag(ATTACHMENT_REMOVE_TAG).performClick()
        composeRule.onNodeWithTag(ATTACHMENT_CLOSE_TAG).performClick()

        assertEquals(listOf(2), shared)
        assertEquals(listOf(2), removed)
        assertEquals(1, closed)
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagCount(tag: String) =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
}
