package de.oswaldpitscheider.hivedirector.core.data.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

// AT-01, AT-06, AT-08, AT-10: the attachment files on this device.
@RunWith(AndroidJUnit4::class)
class FileAttachmentFilesTest {

    private val dir = File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "attachment-files-test").apply { deleteRecursively() }
    private val files = FileAttachmentFiles(dir)

    @After
    fun clean() {
        dir.deleteRecursively()
    }

    @Test
    fun `AT-01 a file is stored under its key and read back`() = runTest {
        files.put("abc.jpg", byteArrayOf(1, 2, 3))

        assertEquals(setOf("abc.jpg"), files.keys())
        assertEquals(listOf<Byte>(1, 2, 3), files.read("abc.jpg")?.toList())
        assertNull(files.read("other.jpg"))
    }

    @Test
    fun `AT-10 the space of all files is counted`() = runTest {
        files.put("a.jpg", ByteArray(10))
        files.put("b.pdf", ByteArray(5))

        assertEquals(15L, files.totalBytes())
    }

    @Test
    fun `AT-08 a file is deleted`() = runTest {
        files.put("a.jpg", ByteArray(1))

        files.delete("a.jpg")
        files.delete("never.jpg")

        assertEquals(emptySet<String>(), files.keys())
    }

    @Test
    fun `AT-06 a damaged mark is no file, survives a new instance and goes when the file arrives`() = runTest {
        files.markDamaged("a.jpg")

        assertEquals(emptySet<String>(), files.keys())
        assertEquals(setOf("a.jpg"), FileAttachmentFiles(dir).damagedKeys())
        files.put("a.jpg", byteArrayOf(1))
        assertEquals(emptySet<String>(), files.damagedKeys())
        assertEquals(0L + 1, files.totalBytes())
    }

    @Test
    fun `a key cannot leave the folder`() = runTest {
        files.put("../escape.jpg", byteArrayOf(1))

        assertEquals(emptySet<String>(), files.keys())
        assertEquals(false, File(dir.parentFile, "escape.jpg").exists())
    }
}
