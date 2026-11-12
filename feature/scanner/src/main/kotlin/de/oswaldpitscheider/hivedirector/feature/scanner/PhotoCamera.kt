package de.oswaldpitscheider.hivedirector.feature.scanner

import android.net.Uri
import androidx.camera.core.ImageCapture
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import java.util.UUID
import javax.inject.Inject

/**
 * The camera preview that takes a photo with every step of [takeSignal] and reports where it stored it (PH-01). The UI
 * tests replace it, as Robolectric has no camera.
 */
interface PhotoCamera {
    @Composable
    fun Preview(takeSignal: Int, outputDir: File, onSaved: (String) -> Unit, onError: (Throwable) -> Unit, modifier: Modifier)
}

/** PH-01: CameraX image capture; no ML Kit takes part. */
class CameraXPhotoCamera @Inject constructor() : PhotoCamera {

    @Composable
    override fun Preview(takeSignal: Int, outputDir: File, onSaved: (String) -> Unit, onError: (Throwable) -> Unit, modifier: Modifier) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val saved = rememberUpdatedState(onSaved)
        val failed = rememberUpdatedState(onError)
        val controller = remember { LifecycleCameraController(context).apply { setEnabledUseCases(CameraController.IMAGE_CAPTURE) } }
        DisposableEffect(lifecycleOwner) {
            controller.bindToLifecycle(lifecycleOwner)
            onDispose { controller.unbind() }
        }
        LaunchedEffect(takeSignal) {
            if (takeSignal == 0) return@LaunchedEffect
            outputDir.mkdirs()
            val file = File(outputDir, "${UUID.randomUUID()}.jpg")
            controller.takePicture(
                ImageCapture.OutputFileOptions.Builder(file).build(),
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) = saved.value(Uri.fromFile(file).toString())

                    override fun onError(exception: androidx.camera.core.ImageCaptureException) = failed.value(exception)
                },
            )
        }
        AndroidView(factory = { PreviewView(it).apply { this.controller = controller } }, modifier = modifier)
    }
}
