package de.oswaldpitscheider.hivedirector.core.ui.qr

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.ResultMetadataType
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

// QR codes: the image shows the content from QrCode.encode (QR-01) and is readable by a scanner.
class QrMatrixTest {

    @Test
    fun `the encoded matrix decodes back to the same content`() {
        val content = "https://hivedirector.app/h/3f2a9c1e-7b4d-4e1a-9c2f-0a1b2c3d4e5f?n=V-2026-014"

        val matrix = QrMatrix.encode(content)

        assertEquals(content, decode(matrix))
    }

    @Test
    fun `hive numbers with umlauts survive the round trip`() {
        val content = "https://hivedirector.app/h/3f2a9c1e-7b4d-4e1a-9c2f-0a1b2c3d4e5f?n=G%C3%B6%C3%9F-3"

        val matrix = QrMatrix.encode(content)

        assertEquals(content, decode(matrix))
    }

    @Test
    fun `the matrix has a quiet zone of four modules`() {
        val matrix = QrMatrix.encode("https://hivedirector.app/h/3f2a9c1e-7b4d-4e1a-9c2f-0a1b2c3d4e5f?n=1")

        val border = (0 until matrix.size).flatMap { i ->
            (0 until QrMatrix.QUIET_ZONE).flatMap { q ->
                listOf(matrix[i, q], matrix[q, i], matrix[i, matrix.size - 1 - q], matrix[matrix.size - 1 - q, i])
            }
        }
        assertTrue(border.none { it })
        // The top-left finder pattern starts right after the quiet zone.
        assertTrue(matrix[QrMatrix.QUIET_ZONE, QrMatrix.QUIET_ZONE])
        assertFalse(matrix[QrMatrix.QUIET_ZONE - 1, QrMatrix.QUIET_ZONE])
    }

    private fun decode(matrix: QrMatrix, scale: Int = 4): String = read(matrix, scale).text

    private fun read(matrix: QrMatrix, scale: Int = 4): Result {
        val side = matrix.size * scale
        val pixels = IntArray(side * side) { index ->
            val x = index % side / scale
            val y = index / side / scale
            if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(side, side, pixels)))
        return QRCodeReader().decode(bitmap, mapOf(DecodeHintType.PURE_BARCODE to true))
    }

    @Test
    fun `QR-51 a code for the app only gets 29 x 29 modules with error correction Q, a link 37 x 37 with M`() {
        fun level(content: String) = read(QrMatrix.encode(content)).resultMetadata[ResultMetadataType.ERROR_CORRECTION_LEVEL]
        val id = UUID.fromString("3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f")
        val number = HiveNumber("V-2026-014")
        val appOnly = QrCode.encode(number, id, codes = LabelCodes.APP_ONLY)
        val link = QrCode.encode(number, id)

        assertEquals(29 + 2 * QrMatrix.QUIET_ZONE, QrMatrix.encode(appOnly).size)
        assertEquals(37 + 2 * QrMatrix.QUIET_ZONE, QrMatrix.encode(link).size)
        assertEquals("Q", level(appOnly))
        assertEquals("M", level(link))
    }
}
