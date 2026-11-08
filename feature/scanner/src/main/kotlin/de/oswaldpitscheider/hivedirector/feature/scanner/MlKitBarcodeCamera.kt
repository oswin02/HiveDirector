package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import javax.inject.Inject

/** QR-20: CameraX preview with Google ML Kit barcode scanning; the model is part of the app (ADR 0023). */
class MlKitBarcodeCamera @Inject constructor() : BarcodeCamera {

    @Composable
    override fun Preview(onCode: (String) -> Unit, torchOn: Boolean, onTorchAvailable: (Boolean) -> Unit, modifier: Modifier) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val report = rememberUpdatedState(onCode)
        val available = rememberUpdatedState(onTorchAvailable)
        val torch = rememberUpdatedState(torchOn)
        val controller = remember { LifecycleCameraController(context) }
        // QR-54: once the camera is open, it says whether it has a torch and gets the torch as wanted, also after the
        // app returns from the background, which closes the camera.
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_START) {
                    controller.initializationFuture.addListener({
                        val hasTorch = controller.cameraInfo?.hasFlashUnit() == true
                        available.value(hasTorch)
                        if (hasTorch) controller.enableTorch(torch.value)
                    }, ContextCompat.getMainExecutor(context))
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        LaunchedEffect(torchOn) {
            if (controller.cameraInfo?.hasFlashUnit() == true) controller.enableTorch(torchOn)
        }
        DisposableEffect(lifecycleOwner) {
            val scanner = BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(FORMATS.first()).build())
            controller.setImageAnalysisAnalyzer(
                ContextCompat.getMainExecutor(context),
                MlKitAnalyzer(listOf(scanner), ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED, ContextCompat.getMainExecutor(context)) { result ->
                    result.getValue(scanner)?.firstNotNullOfOrNull { it.rawValue }?.let { report.value(it) }
                },
            )
            controller.bindToLifecycle(lifecycleOwner)
            onDispose {
                controller.unbind()
                scanner.close()
            }
        }
        AndroidView(factory = { PreviewView(it).apply { this.controller = controller } }, modifier = modifier)
    }

    companion object {
        /** QR-20: only QR codes; other formats are out of scope. */
        val FORMATS: List<Int> = listOf(Barcode.FORMAT_QR_CODE)
    }
}
