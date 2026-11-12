package de.oswaldpitscheider.hivedirector.core.data.attachments

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentImport
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportResult
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportedFile
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/** AT-01 to AT-03: copies a chosen or photographed file into the form it is stored in. The original is only read. */
class AttachmentImporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val log: ErrorLog,
) : AttachmentImport {
    override suspend fun import(kind: AttachmentKind, uri: String): ImportResult = withContext(Dispatchers.IO) {
        val uri = uri.toUri()
        try {
            val type = context.contentResolver.getType(uri) ?: typeOfFile(uri)
            when {
                type == Attachment.MIME_PDF && kind == AttachmentKind.RECEIPT -> pdf(uri)
                type?.startsWith("image/") == true -> image(uri, if (kind == AttachmentKind.PHOTO) Attachment.PHOTO_LONG_SIDE_PX else Attachment.RECEIPT_LONG_SIDE_PX)
                else -> ImportResult.Failed(ImportError.UNSUPPORTED_TYPE)
            }
        } catch (e: IOException) {
            log.error(ErrorArea.ATTACHMENTS, e)
            ImportResult.Failed(ImportError.UNREADABLE)
        } catch (e: SecurityException) {
            log.error(ErrorArea.ATTACHMENTS, e)
            ImportResult.Failed(ImportError.UNREADABLE)
        } catch (e: ImageDecoder.DecodeException) {
            log.error(ErrorArea.ATTACHMENTS, e)
            ImportResult.Failed(ImportError.UNREADABLE)
        }
    }

    /** A file address, e.g. of a photo the camera in the app stored in the cache, has no type of its own: it comes from the ending. */
    private fun typeOfFile(uri: Uri): String? = if (uri.scheme != "file") null else when (uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()) {
        "jpg", "jpeg" -> Attachment.MIME_JPEG
        "png" -> "image/png"
        "webp" -> "image/webp"
        "pdf" -> Attachment.MIME_PDF
        else -> null
    }

    private fun pdf(uri: Uri): ImportResult {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            // One byte more than allowed tells that the file is too big, without reading all of a huge file.
            readLimited(input, Attachment.MAX_PDF_BYTES + 1)
        } ?: return ImportResult.Failed(ImportError.UNREADABLE)
        if (bytes.size > Attachment.MAX_PDF_BYTES) return ImportResult.Failed(ImportError.PDF_TOO_LARGE)
        return ImportResult.Ok(ImportedFile(bytes, Sha256.hex(bytes), Attachment.MIME_PDF, bytes.size, displayName(uri)))
    }

    /** Reads at most [limit] bytes; `InputStream.readNBytes` needs Android 13, the app runs from Android 12. */
    private fun readLimited(input: java.io.InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_BYTES)
        while (out.size() < limit) {
            val read = input.read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    /** The decoder turns the picture upright by its EXIF orientation; compressing the pixels again leaves the metadata out. */
    private fun image(uri: Uri, longSide: Int): ImportResult {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val longest = max(info.size.width, info.size.height)
            if (longest > longSide) {
                val scale = longSide.toDouble() / longest
                decoder.setTargetSize((info.size.width * scale).roundToInt().coerceAtLeast(1), (info.size.height * scale).roundToInt().coerceAtLeast(1))
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val out = ByteArrayOutputStream()
        val written = bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        bitmap.recycle()
        if (!written) return ImportResult.Failed(ImportError.UNREADABLE)
        val bytes = out.toByteArray()
        return ImportResult.Ok(ImportedFile(bytes, Sha256.hex(bytes), Attachment.MIME_JPEG, bytes.size, null))
    }

    private fun displayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private companion object {
        const val JPEG_QUALITY = 85
        const val BUFFER_BYTES = 8192
    }
}
