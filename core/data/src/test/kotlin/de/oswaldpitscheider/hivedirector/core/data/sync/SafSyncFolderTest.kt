package de.oswaldpitscheider.hivedirector.core.data.sync

import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.sync.FolderRead
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFileCompression
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.shadows.ShadowContentResolver
import java.io.File

/**
 * The adapter for the system's folder dialog against a small document provider in a temporary folder (#157).
 * SY-03: the file is read and written through the provider, whichever app offers it.
 * SY-06: a folder that cannot be reached any more reads as lost and is reported to the error log.
 * SY-07: a file that is not gzip goes on as text, so the codec can report it as damaged.
 */
@RunWith(AndroidJUnit4::class)
class SafSyncFolderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val root = File(context.cacheDir, "saf-test").apply { deleteRecursively(); mkdirs() }
    private val log = FakeErrorLog()
    private val folder = SafSyncFolder(context, log)
    private val folderUri = DocumentsContract.buildTreeDocumentUri(AUTHORITY, ROOT_ID).toString()
    private lateinit var provider: TestProvider

    @Before
    fun register() {
        val info = ProviderInfo().apply {
            authority = AUTHORITY
            exported = true
            grantUriPermissions = true
            readPermission = "android.permission.MANAGE_DOCUMENTS"
            writePermission = "android.permission.MANAGE_DOCUMENTS"
        }
        provider = Robolectric.buildContentProvider(TestProvider::class.java).create(info).get()
        provider.root = root
        ShadowContentResolver.registerProviderInternal(AUTHORITY, LegacyCalls(provider).also { it.attachInfo(context, info) })
    }

    @After
    fun clean() {
        root.deleteRecursively()
    }

    private fun file() = File(root, SafSyncFolder.FILE_NAME)

    @Test
    fun `SY-03 a folder without a sync file reads as missing`() = runTest {
        assertEquals(FolderRead.Missing, folder.read(folderUri))
    }

    @Test
    fun `SY-03 the file is written packed and read back unpacked`() = runTest {
        assertTrue(folder.write(folderUri, "{\"a\":1}"))

        assertEquals("{\"a\":1}", SyncFileCompression.decompress(file().readBytes()))
        assertEquals(FolderRead.Content("{\"a\":1}"), folder.read(folderUri))
    }

    @Test
    fun `SY-03 a shorter text leaves nothing of the old file behind`() = runTest {
        folder.write(folderUri, "x".repeat(2_000))
        folder.write(folderUri, "short")

        assertEquals(FolderRead.Content("short"), folder.read(folderUri))
    }

    @Test
    fun `SY-07 a file saved unpacked is read as text`() = runTest {
        file().writeText("not gzip")

        assertEquals(FolderRead.Content("not gzip"), folder.read(folderUri))
    }

    @Test
    fun `SY-03 the folder shows its name`() = runTest {
        assertEquals("Sync", folder.displayName(folderUri))
    }

    @Test
    fun `SY-06 a folder that does not exist any more is lost`() = runTest {
        val gone = DocumentsContract.buildTreeDocumentUri(AUTHORITY, "gone").toString()

        assertEquals(FolderRead.Lost, folder.read(gone))
        assertFalse(folder.write(gone, "text"))
        assertNull(folder.displayName(gone))
    }

    @Test
    fun `SY-06 a folder that is not a tree address is lost`() = runTest {
        assertEquals(FolderRead.Lost, folder.read("not a folder"))
        assertFalse(folder.write("not a folder", "text"))
    }

    @Test
    fun `SY-06 a removed permission reads as lost and the file stays untouched`() = runTest {
        file().writeText("content")
        provider.failure = SecurityException("permission revoked")

        // DocumentFile swallows the exception itself, so nothing reaches the error log here.
        assertEquals(FolderRead.Lost, folder.read(folderUri))
        assertFalse(folder.write(folderUri, "text"))
        assertEquals("content", file().readText())
    }

    @Test
    fun `SY-06 an unreadable file reads as lost and goes to the error log`() = runTest {
        file().writeText("content")
        provider.openFailure = java.io.FileNotFoundException("gone")

        assertEquals(FolderRead.Lost, folder.read(folderUri))
        assertEquals(1, log.errors.size)
        assertEquals(ErrorArea.SYNC_FOLDER, log.errors.single().first)
    }

    /** Robolectric calls a provider the way before Android 8, which a document provider refuses; this passes the calls on. */
    private class LegacyCalls(private val documents: DocumentsProvider) : android.content.ContentProvider() {
        override fun onCreate() = true

        override fun query(uri: android.net.Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? =
            documents.query(uri, projection, android.os.Bundle.EMPTY, null)

        override fun openFile(uri: android.net.Uri, mode: String): ParcelFileDescriptor? = documents.openFile(uri, mode)

        override fun call(method: String, arg: String?, extras: android.os.Bundle?): android.os.Bundle? =
            documents.call(AUTHORITY, method, arg, extras)

        override fun getType(uri: android.net.Uri): String? = documents.getType(uri)
        override fun insert(uri: android.net.Uri, values: android.content.ContentValues?): android.net.Uri? = null
        override fun delete(uri: android.net.Uri, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun update(uri: android.net.Uri, values: android.content.ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    }

    /** A provider with one folder, [root], and the files in it. */
    class TestProvider : DocumentsProvider() {
        lateinit var root: File
        var failure: SecurityException? = null
        var openFailure: java.io.IOException? = null

        override fun onCreate() = true

        override fun queryRoots(projection: Array<out String>?): Cursor = MatrixCursor(projection ?: arrayOf(DocumentsContract.Root.COLUMN_ROOT_ID))

        override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
            failure?.let { throw it }
            val cursor = MatrixCursor(projection ?: DEFAULT_COLUMNS)
            if (documentId == ROOT_ID) addRow(cursor, ROOT_ID, "Sync", Document.MIME_TYPE_DIR) else {
                val file = File(root, documentId)
                if (file.exists()) addRow(cursor, documentId, file.name, "application/octet-stream")
            }
            return cursor
        }

        override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor {
            failure?.let { throw it }
            val cursor = MatrixCursor(projection ?: DEFAULT_COLUMNS)
            root.listFiles().orEmpty().forEach { addRow(cursor, it.name, it.name, "application/octet-stream") }
            return cursor
        }

        override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
            openFailure?.let { throw it }
            return ParcelFileDescriptor.open(File(root, documentId), ParcelFileDescriptor.parseMode(mode))
        }

        override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
            File(root, displayName).createNewFile()
            return displayName
        }

        override fun isChildDocument(parentDocumentId: String, documentId: String) = true

        private fun addRow(cursor: MatrixCursor, id: String, name: String, mime: String) {
            cursor.newRow()
                .add(Document.COLUMN_DOCUMENT_ID, id)
                .add(Document.COLUMN_DISPLAY_NAME, name)
                .add(Document.COLUMN_MIME_TYPE, mime)
                .add(Document.COLUMN_FLAGS, Document.FLAG_SUPPORTS_WRITE)
                .add(Document.COLUMN_SIZE, null)
                .add(Document.COLUMN_LAST_MODIFIED, 0L)
        }

        private companion object {
            val DEFAULT_COLUMNS = arrayOf(
                Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
                Document.COLUMN_FLAGS, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED,
            )
        }
    }

    private companion object {
        const val AUTHORITY = "de.oswaldpitscheider.hivedirector.test.documents"
        const val ROOT_ID = "root"
    }
}
