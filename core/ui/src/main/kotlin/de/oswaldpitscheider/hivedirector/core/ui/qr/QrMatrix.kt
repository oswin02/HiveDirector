package de.oswaldpitscheider.hivedirector.core.ui.qr

import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import de.oswaldpitscheider.hivedirector.core.model.QrCode

/**
 * The dark (`true`) and light modules of a QR code, including the quiet zone.
 * The content comes from `QrCode.encode` in `:core:model`; this class only draws it.
 */
class QrMatrix private constructor(val size: Int, private val modules: BooleanArray) {

    operator fun get(x: Int, y: Int): Boolean = modules[y * size + x]

    companion object {
        /** Light border in modules that scanners need around the code. */
        const val QUIET_ZONE = 4

        /** QR-51: codes for the app only with error correction Q, links with M. */
        fun encode(content: String): QrMatrix {
            val hints = mapOf(EncodeHintType.CHARACTER_SET to Charsets.UTF_8.name())
            val level = when (QrCode.correction(content)) {
                QrCode.Correction.M -> ErrorCorrectionLevel.M
                QrCode.Correction.Q -> ErrorCorrectionLevel.Q
            }
            val code = Encoder.encode(content, level, hints).matrix
            val size = code.width + 2 * QUIET_ZONE
            val modules = BooleanArray(size * size) { index ->
                val x = index % size - QUIET_ZONE
                val y = index / size - QUIET_ZONE
                x in 0 until code.width && y in 0 until code.height && code.get(x, y).toInt() == 1
            }
            return QrMatrix(size, modules)
        }
    }
}
