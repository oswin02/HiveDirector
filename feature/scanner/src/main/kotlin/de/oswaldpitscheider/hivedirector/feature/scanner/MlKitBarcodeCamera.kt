package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import javax.inject.Inject

/** QR-20: CameraX preview with Google ML Kit barcode scanning; the model is part of the app (ADR 0023). */
class MlKitBarcodeCamera @Inject constructor() : BarcodeCamera {

    @Composable
    override fun Preview(onCode: (String) -> Unit, modifier: Modifier) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val report = rememberUpdatedState(onCode)
        val controller = remember { LifecycleCameraController(context) }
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
