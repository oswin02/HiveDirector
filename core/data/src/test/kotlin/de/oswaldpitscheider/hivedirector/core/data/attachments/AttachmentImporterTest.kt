package de.oswaldpitscheider.hivedirector.core.data.attachments

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportResult
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowContentResolver
import java.io.File

// AT-01 to AT-03: what is stored of a file the beekeeper adds.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AttachmentImporterTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dir = File(context.cacheDir, "importer-test").apply { deleteRecursively(); mkdirs() }
    private val log = FakeErrorLog()
    private val importer = AttachmentImporter(context, log)

    /** Serves the files of [dir] under `content://importer/<name>`, with the type from the ending. */
    class Files : ContentProvider() {
        lateinit var dir: File
        override fun onCreate() = true
        override fun getType(uri: Uri): String? = when (uri.lastPathSegment?.substringAfterLast('.')) {
            "jpg" -> "image/jpeg"
            "png" -> "image/png"
            "pdf" -> "application/pdf"
            "txt" -> "text/plain"
            else -> null
        }
        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
            val file = File(dir, uri.lastPathSegment!!)
            if (!file.exists()) throw java.io.FileNotFoundException(uri.toString())
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        }
        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor =
            MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply { addRow(arrayOf(uri.lastPathSegment)) }
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    }

    @Before
    fun register() {
        val provider = Robolectric.buildContentProvider(Files::class.java).create("importer").get()
        provider.dir = dir
        ShadowContentResolver.registerProviderInternal("importer", provider)
    }

    @After
    fun clean() {
        dir.deleteRecursively()
    }

    private fun image(name: String, width: Int, height: Int, format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG): Uri {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFE0A030.toInt()) }
        File(dir, name).outputStream().use { bitmap.compress(format, 90, it) }
        return Uri.parse("content://importer/$name")
    }

    private fun sizeOf(bytes: ByteArray): Pair<Int, Int> =
        BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, it) }.let { it.outWidth to it.outHeight }

    private suspend fun ok(kind: AttachmentKind, uri: Uri) = (importer.import(kind, uri.toString()) as ImportResult.Ok).file

    @Test
    fun `AT-02 a photo is shrunk to 1600 pixels on its longer side and stored as JPEG`() = runTest {
        val file = ok(AttachmentKind.PHOTO, image("big.jpg", 4000, 3000))

        assertEquals(1600 to 1200, sizeOf(file.bytes))
        assertEquals(Attachment.MIME_JPEG, file.mimeType)
        assertEquals(file.bytes.size, file.sizeBytes)
        assertEquals(Sha256.hex(file.bytes), file.hash)
    }

    @Test
    fun `AT-02 a portrait photo and a small photo keep their proportions, a small one is not enlarged`() = runTest {
        assertEquals(1200 to 1600, sizeOf(ok(AttachmentKind.PHOTO, image("tall.jpg", 3000, 4000)).bytes))
        assertEquals(800 to 600, sizeOf(ok(AttachmentKind.PHOTO, image("small.jpg", 800, 600)).bytes))
    }

    @Test
    fun `AT-02 the stored photo carries no EXIF data`() = runTest {
        val file = ok(AttachmentKind.PHOTO, image("exif.jpg", 1000, 800))

        assertFalse(String(file.bytes, Charsets.ISO_8859_1).contains("Exif"))
    }

    @Test
    fun `AT-02 a PNG is converted to JPEG`() = runTest {
        val file = ok(AttachmentKind.PHOTO, image("shot.png", 500, 500, Bitmap.CompressFormat.PNG))

        assertEquals(Attachment.MIME_JPEG, file.mimeType)
        assertEquals(500 to 500, sizeOf(file.bytes))
    }

    @Test
    fun `PH-01 a photo that the camera in the app stored as a file is shrunk like any other`() = runTest {
        image("camera.jpg", 4000, 3000)

        val file = ok(AttachmentKind.PHOTO, Uri.fromFile(File(dir, "camera.jpg")))

        assertEquals(1600 to 1200, sizeOf(file.bytes))
    }

    @Test
    fun `AT-03 a receipt image is shrunk to 2000 pixels`() = runTest {
        assertEquals(2000 to 1500, sizeOf(ok(AttachmentKind.RECEIPT, image("receipt.jpg", 4000, 3000)).bytes))
    }

    @Test
    fun `AT-03 a PDF receipt is stored unchanged with its name`() = runTest {
        File(dir, "rechnung.pdf").writeBytes("%PDF-1.4 content".encodeToByteArray())

        val file = ok(AttachmentKind.RECEIPT, Uri.parse("content://importer/rechnung.pdf"))

        assertEquals("%PDF-1.4 content", String(file.bytes))
        assertEquals(Attachment.MIME_PDF, file.mimeType)
        assertEquals("rechnung.pdf", file.fileName)
    }

    @Test
    fun `AT-03 a PDF over 10 MB is refused`() = runTest {
        File(dir, "huge.pdf").writeBytes(ByteArray(Attachment.MAX_PDF_BYTES + 1))

        assertEquals(ImportResult.Failed(ImportError.PDF_TOO_LARGE), importer.import(AttachmentKind.RECEIPT, "content://importer/huge.pdf"))
    }

    @Test
    fun `AT-03 other types are refused, and a PDF is no photo`() = runTest {
        File(dir, "notes.txt").writeText("hello")
        File(dir, "a.pdf").writeBytes(byteArrayOf(1))

        assertEquals(ImportResult.Failed(ImportError.UNSUPPORTED_TYPE), importer.import(AttachmentKind.RECEIPT, "content://importer/notes.txt"))
        assertEquals(ImportResult.Failed(ImportError.UNSUPPORTED_TYPE), importer.import(AttachmentKind.PHOTO, "content://importer/a.pdf"))
    }

    @Test
    fun `a file that cannot be read is refused and goes to the error log`() = runTest {
        val result = importer.import(AttachmentKind.PHOTO, "content://importer/missing.jpg")

        assertEquals(ImportResult.Failed(ImportError.UNREADABLE), result)
        assertTrue(log.errors.all { it.first == ErrorArea.ATTACHMENTS } && log.errors.isNotEmpty())
    }
}
