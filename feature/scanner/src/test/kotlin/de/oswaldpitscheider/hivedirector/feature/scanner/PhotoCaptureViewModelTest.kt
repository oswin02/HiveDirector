package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// PH-01: taking one or several photos in a row with the camera in the app.
class PhotoCaptureViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val captured = CapturedPhotos()
    private val log = FakeErrorLog()
    private fun capture(remaining: Int = 10) = PhotoCaptureViewModel(remaining, captured, log)

    @Test
    fun `PH-01 every photo taken is handed over to the inspection and counted`() {
        val viewModel = capture()

        viewModel.onSaved("file:///cache/photos/1.jpg")
        viewModel.onSaved("file:///cache/photos/2.jpg")

        assertEquals(listOf("file:///cache/photos/1.jpg", "file:///cache/photos/2.jpg"), captured.photos.value)
        assertEquals(2, viewModel.state.value.taken)
        assertTrue(viewModel.state.value.canShoot)
    }

    @Test
    fun `PH-01 the shutter stops when the inspection can hold no more photos`() {
        val viewModel = capture(remaining = 2)
        viewModel.onSaved("file:///1.jpg")
        viewModel.onSaved("file:///2.jpg")

        assertFalse(viewModel.state.value.canShoot)
        viewModel.shoot()
        assertEquals(0, viewModel.state.value.shutter)
    }

    @Test
    fun `each tap on the shutter asks the camera for one photo`() {
        val viewModel = capture()

        viewModel.shoot()
        viewModel.shoot()

        assertEquals(2, viewModel.state.value.shutter)
    }

    @Test
    fun `a failed shot goes to the error log and says so`() {
        val viewModel = capture()

        viewModel.onError(IllegalStateException("camera closed"))

        assertEquals(ErrorArea.ATTACHMENTS, log.errors.single().first)
        assertTrue(viewModel.state.value.failed)
        viewModel.failureShown()
        assertFalse(viewModel.state.value.failed)
    }
}
