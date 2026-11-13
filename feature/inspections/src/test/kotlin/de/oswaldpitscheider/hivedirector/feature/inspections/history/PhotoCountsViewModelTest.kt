package de.oswaldpitscheider.hivedirector.feature.inspections.history

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// PH-05: the number of photos per inspection in the history.
class PhotoCountsViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val attachments = FakeAttachmentRepository()
    private val first = UUID.randomUUID()
    private val second = UUID.randomUUID()

    private fun photo(inspection: UUID, position: Int) = Attachment(
        meta = testMeta(), inspectionId = inspection, purchaseId = null, kind = AttachmentKind.PHOTO, hash = "a".repeat(63) + position,
        mimeType = Attachment.MIME_JPEG, sizeBytes = 1000, fileName = null, position = position,
    )

    @Test
    fun `PH-05 each inspection with photos has its count, an inspection without has none`() {
        attachments.attachments.value = listOf(photo(first, 0), photo(first, 1), photo(second, 0))
        val viewModel = PhotoCountsViewModel(attachments)
        viewModel.counts.onEach { }.launchIn(kotlinx.coroutines.CoroutineScope(main.dispatcher))

        assertEquals(mapOf(first to 2, second to 1), viewModel.counts.value)
    }
}
