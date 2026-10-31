package de.oswaldpitscheider.hivedirector.core.ui.qr

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * Draws [content] as a QR code. Always black on white, independent of the theme,
 * so that scanners read it in dark mode too.
 */
@Composable
fun QrImage(content: String, contentDescription: String?, modifier: Modifier = Modifier) {
    val matrix = remember(content) { QrMatrix.encode(content) }
    val semantics = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier.aspectRatio(1f).then(semantics)) {
        val module = size.minDimension / matrix.size
        drawRect(Color.White)
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix[x, y]) {
                    drawRect(Color.Black, topLeft = Offset(x * module, y * module), size = Size(module, module))
                }
            }
        }
    }
}
