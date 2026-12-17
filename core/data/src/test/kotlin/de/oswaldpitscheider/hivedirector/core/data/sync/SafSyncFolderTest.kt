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

    private fun attachmentFile(key: String) = File(File(root, "attachments"), key)

    @Test
    fun `AT-04 a file is written to the folder attachments next to the sync file, which is created on the first file`() = runTest {
        assertTrue(folder.write(folderUri, "abc.jpg", byteArrayOf(1, 2, 3)))

        assertEquals(listOf<Byte>(1, 2, 3), attachmentFile("abc.jpg").readBytes().toList())
        assertTrue(folder.write(folderUri, "def.pdf", byteArrayOf(4)))
        assertEquals(setOf("abc.jpg", "def.pdf"), folder.list(folderUri)?.keys)
    }

    @Test
    fun `AT-05 the listing is empty without the folder attachments, and a file is read back`() = runTest {
        assertEquals(emptySet<String>(), folder.list(folderUri)?.keys)
        folder.write(folderUri, "abc.jpg", byteArrayOf(9, 8))

        assertEquals(listOf<Byte>(9, 8), folder.read(folderUri, "abc.jpg")?.toList())
        assertNull(folder.read(folderUri, "missing.jpg"))
    }

    @Test
    fun `AT-04 a file is not written twice, an existing one is replaced by the same name`() = runTest {
        folder.write(folderUri, "abc.jpg", ByteArray(2_000) { 1 })
        folder.write(folderUri, "abc.jpg", byteArrayOf(5))

        assertEquals(listOf<Byte>(5), attachmentFile("abc.jpg").readBytes().toList())
    }

    @Test
    fun `AT-08 a file is deleted from the folder attachments`() = runTest {
        folder.write(folderUri, "abc.jpg", byteArrayOf(1))

        assertTrue(folder.delete(folderUri, "abc.jpg"))

        assertEquals(emptySet<String>(), folder.list(folderUri)?.keys)
        assertTrue(folder.delete(folderUri, "abc.jpg"))
    }

    @Test
    fun `SY-26 SY-27 conflict copies are listed with a stamp, read, and deleted on request, nothing else`() = runTest {
        folder.write(folderUri, "main")
        File(root, "hivedirector-bees (1).json.gz").writeBytes(SyncFileCompression.compress("copy"))
        File(root, "notes.json.gz").writeText("x")

        assertEquals(listOf("hivedirector-bees (1).json.gz"), folder.conflictCopies(folderUri)?.map { it.name })
        assertEquals(FolderRead.Content("copy"), folder.readCopy(folderUri, "hivedirector-bees (1).json.gz"))
        assertEquals(false, folder.deleteCopy(folderUri, SafSyncFolder.FILE_NAME))
        assertTrue(file().exists())
        assertEquals(true, folder.deleteCopy(folderUri, "hivedirector-bees (1).json.gz"))
        assertEquals(emptyList<String>(), folder.conflictCopies(folderUri)?.map { it.name })
        assertTrue(File(root, "notes.json.gz").exists())
    }

    @Test
    fun `SY-06 the listing tells the time of change and a lost folder is null`() = runTest {
        folder.write(folderUri, "abc.jpg", byteArrayOf(1))
        attachmentFile("abc.jpg").setLastModified(1_700_000_000_000)

        assertEquals(java.time.Instant.ofEpochMilli(1_700_000_000_000), folder.list(folderUri)?.get("abc.jpg"))
        val gone = DocumentsContract.buildTreeDocumentUri(AUTHORITY, "gone").toString()
        assertNull(folder.list(gone))
        assertFalse(folder.write(gone, "abc.jpg", byteArrayOf(1)))
        assertNull(folder.read(gone, "abc.jpg"))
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

        /** SY-33: a write that is cut off: the file opened for writing is emptied, then the write fails. */
        var interruptWrites = false

        /** SY-33: whether the provider renames documents. */
        var canRename = true

        override fun onCreate() = true

        override fun queryRoots(projection: Array<out String>?): Cursor = MatrixCursor(projection ?: arrayOf(DocumentsContract.Root.COLUMN_ROOT_ID))

        private fun fileOf(documentId: String): File = if (documentId == ROOT_ID) root else File(root, documentId)

        override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
            failure?.let { throw it }
            val cursor = MatrixCursor(projection ?: DEFAULT_COLUMNS)
            val file = fileOf(documentId)
            if (file.exists()) addRow(cursor, documentId, if (documentId == ROOT_ID) "Sync" else file.name, file)
            return cursor
        }

        override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor {
            failure?.let { throw it }
            val cursor = MatrixCursor(projection ?: DEFAULT_COLUMNS)
            val prefix = if (parentDocumentId == ROOT_ID) "" else "$parentDocumentId/"
            fileOf(parentDocumentId).listFiles().orEmpty().forEach { addRow(cursor, prefix + it.name, it.name, it) }
            return cursor
        }

        override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
            openFailure?.let { throw it }
            if (interruptWrites && 'w' in mode) {
                fileOf(documentId).writeBytes(ByteArray(0))
                throw java.io.IOException("write interrupted")
            }
            return ParcelFileDescriptor.open(fileOf(documentId), ParcelFileDescriptor.parseMode(mode))
        }

        override fun renameDocument(documentId: String, displayName: String): String? {
            if (!canRename) throw UnsupportedOperationException("rename")
            val from = fileOf(documentId)
            from.renameTo(File(from.parentFile, displayName))
            val parent = documentId.substringBeforeLast('/', "")
            return if (parent.isEmpty()) displayName else "$parent/$displayName"
        }

        override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
            val prefix = if (parentDocumentId == ROOT_ID) "" else "$parentDocumentId/"
            val file = File(fileOf(parentDocumentId), displayName)
            if (mimeType == Document.MIME_TYPE_DIR) file.mkdir() else file.createNewFile()
            return prefix + displayName
        }

        override fun deleteDocument(documentId: String) {
            fileOf(documentId).deleteRecursively()
        }

        override fun isChildDocument(parentDocumentId: String, documentId: String) = true

        private fun addRow(cursor: MatrixCursor, id: String, name: String, file: File) {
            cursor.newRow()
                .add(Document.COLUMN_DOCUMENT_ID, id)
                .add(Document.COLUMN_DISPLAY_NAME, name)
                .add(Document.COLUMN_MIME_TYPE, if (file.isDirectory) Document.MIME_TYPE_DIR else "application/octet-stream")
                .add(Document.COLUMN_FLAGS, Document.FLAG_SUPPORTS_WRITE or Document.FLAG_SUPPORTS_DELETE or Document.FLAG_DIR_SUPPORTS_CREATE or (if (canRename) Document.FLAG_SUPPORTS_RENAME else 0))
                .add(Document.COLUMN_SIZE, file.length())
                .add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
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

    @Test
    fun `SY-33 a write that is cut off leaves the old file, and no temporary file stays`() = runTest {
        folder.write(folderUri, "old")
        provider.interruptWrites = true

        assertFalse(folder.write(folderUri, "new"))

        provider.interruptWrites = false
        assertEquals(FolderRead.Content("old"), folder.read(folderUri))
        assertTrue(folder.write(folderUri, "new"))
        assertEquals(FolderRead.Content("new"), folder.read(folderUri))
        assertEquals(listOf(SafSyncFolder.FILE_NAME), root.list()!!.toList())
    }

    @Test
    fun `SY-33 a folder app that cannot rename gets the file written in place`() = runTest {
        provider.canRename = false
        folder.write(folderUri, "old")

        assertTrue(folder.write(folderUri, "new"))

        assertEquals(FolderRead.Content("new"), folder.read(folderUri))
        assertEquals(listOf(SafSyncFolder.FILE_NAME), root.list()!!.toList())
    }

    @Test
    fun `SY-33 an attachment write that is cut off leaves no half file under its name`() = runTest {
        provider.interruptWrites = true

        assertFalse(folder.write(folderUri, "abc.jpg", byteArrayOf(1, 2, 3)))

        provider.interruptWrites = false
        assertEquals(emptySet<String>(), folder.list(folderUri)?.keys)
    }

    @Test
    fun `SY-37 a file larger than 32 MB reads as too large`() = runTest {
        file().writeBytes(ByteArray(SyncFileCompression.MAX_PACKED_BYTES + 1))

        assertEquals(FolderRead.TooLarge, folder.read(folderUri))
    }

    @Test
    fun `SY-39 the stamp of a file is its size and time of change, and null without the file`() = runTest {
        assertNull(folder.stamp(folderUri, de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea.Bees))
        folder.write(folderUri, "text")
        file().setLastModified(1_700_000_000_000)

        assertEquals("${file().length()}:1700000000000", folder.stamp(folderUri, de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea.Bees))
    }
}
