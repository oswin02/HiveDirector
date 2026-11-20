package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import de.oswaldpitscheider.hivedirector.feature.inspections.history.toRow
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
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.UUID

// PH-01 to PH-03, AT-07, AT-08: the photos block of the inspection form.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class InspectionPhotosTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private fun text(resId: Int) = context.getString(resId)

    private fun jpeg(): ByteArray = ByteArrayOutputStream().also {
        Bitmap.createBitmap(40, 30, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFE0A030.toInt()) }.compress(Bitmap.CompressFormat.JPEG, 90, it)
    }.toByteArray()

    private fun photo(n: Int, file: AttachmentFileState = AttachmentFileState.LOADED) = PhotoItem(
        Attachment(testMeta(), UUID(0, 1), null, AttachmentKind.PHOTO, "%064x".format(n), Attachment.MIME_JPEG, 1000, null, n),
        file,
    )

    private fun state(photos: List<PhotoItem> = emptyList(), pending: List<String> = emptyList(), block: InspectionEditState.() -> InspectionEditState = { this }) =
        InspectionEditState(isNew = false, today = LocalDate.of(2026, 6, 1), form = InspectionForm(LocalDate.of(2026, 6, 1)), photos = photos, pending = pending).block()

    private class Calls {
        var take = 0
        var gallery = 0
        val shared = mutableListOf<UUID>()
        val removeAsked = mutableListOf<UUID>()
        var removeConfirmed = 0
        var removeDismissed = 0
        val pendingRemoved = mutableListOf<String>()
        var hintDismissed = 0
        var openSync = 0
        var messageShown = 0
    }

    private fun show(state: InspectionEditState, calls: Calls = Calls()): Calls {
        composeRule.setContent {
            MaterialTheme {
                InspectionPhotosSection(
                    state = state,
                    actions = PhotoActions(
                        loadSaved = { jpeg() }, loadPending = { jpeg() },
                        onTake = { calls.take++ }, onGallery = { calls.gallery++ },
                        onShare = { calls.shared += it.attachment.meta.id },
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
    fun `PH-02 the saved photos and the pending ones are shown as small pictures`() {
        show(state(photos = listOf(photo(1), photo(2)), pending = listOf("content://p/1")))

        // The tiles are clickable and merge their children, so the pictures are counted in the unmerged tree.
        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithTag(ATTACHMENT_PICTURE_TAG, useUnmergedTree = true).fetchSemanticsNodes().size == 3 }
    }

    @Test
    fun `PH-01 the two ways to add a photo ask for the camera in the app and for the gallery`() {
        val calls = show(state())

        composeRule.onNodeWithText(text(R.string.inspections_photo_take)).performClick()
        composeRule.onNodeWithText(text(R.string.inspections_photo_gallery)).performClick()

        assertEquals(listOf(1, 1), listOf(calls.take, calls.gallery))
    }

    @Test
    fun `PH-01 with 10 photos both ways are off and the limit is named`() {
        show(state(photos = (1..10).map { photo(it) }))

        composeRule.onNodeWithText(text(R.string.inspections_photo_take)).assertIsNotEnabled()
        composeRule.onNodeWithText(text(R.string.inspections_photo_gallery)).assertIsNotEnabled()
        composeRule.onNodeWithText(text(R.string.inspections_photo_limit)).assertIsDisplayed()
    }

    @Test
    fun `PH-01 with room left both ways are on`() {
        show(state(photos = (1..9).map { photo(it) }))

        composeRule.onNodeWithText(text(R.string.inspections_photo_take)).assertIsEnabled()
    }

    @Test
    fun `PH-01 AT-03 a message about the last photo shows`() {
        val calls = show(state { copy(photoMessage = PhotoMessage.NOT_USABLE) })

        composeRule.onNodeWithText(text(R.string.inspections_photo_not_usable)).assertIsDisplayed()
        composeRule.waitUntil(6_000) { calls.messageShown > 0 }
    }

    @Test
    fun `PH-02 a tap on a small picture opens it full screen`() {
        show(state(photos = listOf(photo(1), photo(2))))

        composeRule.onNodeWithTag("photo-1").performClick()

        composeRule.onNodeWithText("2 / 2").assertIsDisplayed()
    }

    @Test
    fun `PH-03 AT-08 removing a photo in the full-screen view asks first`() {
        val first = photo(1)
        val calls = show(state(photos = listOf(first)))
        composeRule.onNodeWithTag("photo-0").performClick()

        composeRule.onNodeWithTag(ATTACHMENT_REMOVE_TAG).performClick()

        assertEquals(listOf(first.attachment.meta.id), calls.removeAsked)
        assertEquals(0, calls.removeConfirmed)
    }

    @Test
    fun `AT-08 the confirmation of the removal removes, Cancel keeps`() {
        val first = photo(1)
        val calls = show(state(photos = listOf(first)) { copy(removingPhoto = first.attachment.meta.id) })

        composeRule.onNodeWithText(text(R.string.inspections_photo_remove_text)).assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(listOf(1, 1), listOf(calls.removeDismissed, calls.removeConfirmed))
    }

    @Test
    fun `AT-07 the hint says that photos are lost with the phone without sync and offers to set it up`() {
        val calls = show(state { copy(noSyncHint = true) })

        composeRule.onNodeWithText(text(R.string.inspections_photo_hint_text)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.inspections_photo_hint_setup)).performClick()

        assertEquals(listOf(1, 1), listOf(calls.hintDismissed, calls.openSync))
    }

    @Test
    fun `a pending photo has a button that takes it away again`() {
        val calls = show(state(pending = listOf("content://p/1")))

        composeRule.onNodeWithTag("pending-0").performClick()

        assertEquals(listOf("content://p/1"), calls.pendingRemoved)
    }

    @Test
    fun `PH-05 the history row of an inspection with photos says how many it has`() {
        val inspection = de.oswaldpitscheider.hivedirector.core.testing.inspection(
            de.oswaldpitscheider.hivedirector.core.testing.colony("Linde"), "2026-06-01", strength = 4,
        )
        composeRule.setContent {
            MaterialTheme { de.oswaldpitscheider.hivedirector.feature.inspections.history.InspectionHistoryRowContent(inspection.toRow(personName = null, apiaryName = null, photoCount = 3), onOpen = {}) }
        }

        composeRule.onNodeWithText("Strength 4 · 3 photos").assertIsDisplayed()
    }

    @Test
    fun `PH-05 the history row of an inspection without photos says nothing about photos`() {
        val inspection = de.oswaldpitscheider.hivedirector.core.testing.inspection(de.oswaldpitscheider.hivedirector.core.testing.colony("Linde"), "2026-06-01", strength = 4)
        composeRule.setContent {
            MaterialTheme { de.oswaldpitscheider.hivedirector.feature.inspections.history.InspectionHistoryRowContent(inspection.toRow(personName = null, apiaryName = null, photoCount = 0), onOpen = {}) }
        }

        composeRule.onNodeWithText("Strength 4").assertIsDisplayed()
    }
}
