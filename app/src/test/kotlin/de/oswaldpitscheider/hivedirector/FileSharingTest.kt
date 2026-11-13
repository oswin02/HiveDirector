package de.oswaldpitscheider.hivedirector

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.ui.share.AttachmentSharing
import de.oswaldpitscheider.hivedirector.core.ui.share.CacheFileSharing
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// The FileProviders of the feature modules, as merged into the app, with the AndroidX Core in use (#93).
@RunWith(AndroidJUnit4::class)
class FileSharingTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    /**
     * FileProvider keeps the folders of each provider for the whole process; Robolectric gives every test a new
     * data folder, so a path read in another test would point to that test's folder.
     */
    @Before
    @After
    fun forgetProviderFolders() {
        FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.let { (it.get(null) as MutableMap<*, *>).clear() }
    }

    private fun shared(authoritySuffix: String, folder: String, fileName: String): Uri {
        val chooser = CacheFileSharing.shareIntent(context, authoritySuffix, folder, fileName, "text/plain") {
            it.write("HiveDirector".encodeToByteArray())
        }
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        return IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java)!!
    }

    private fun Uri.text(): String = context.contentResolver.openInputStream(this)!!.use { it.readBytes().decodeToString() }

    @Test
    fun `QR-16 the label PDF is shared as a content link that other apps can read`() {
        val uri = shared("labels", "labels", "labels.pdf")

        assertEquals("content", uri.scheme)
        assertEquals("${context.packageName}.labels", uri.authority)
        assertEquals("HiveDirector", uri.text())
    }

    @Test
    fun `ER-05 the error report is shared as a content link that other apps can read`() {
        val uri = shared("errorreport", "error-report", "report.txt")

        assertEquals("content", uri.scheme)
        assertEquals("${context.packageName}.errorreport", uri.authority)
        assertEquals("HiveDirector", uri.text())
    }

    @Test
    fun `TR-05 TT-07 VL-08 the register, the hours and the logbook are shared from the cache of their own folders`() {
        listOf("register" to "register.pdf", "time" to "hours.csv", "logbook" to "logbook.csv").forEach { (name, file) ->
            val dir = java.io.File(context.cacheDir, name).apply { mkdirs() }
            val cached = java.io.File(dir, file).apply { writeText("HiveDirector") }

            val chooser = CacheFileSharing.shareFile(context, name, cached, "text/plain")
            val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
            val uri = IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java)!!

            assertEquals(name, "content", uri.scheme)
            assertEquals("${context.packageName}.$name", uri.authority)
            assertEquals(name, "HiveDirector", uri.text())
        }
    }

    @Test
    fun `PH-03 AT-05 a stored photo or receipt is shared and opened through the one attachment provider`() {
        val dir = java.io.File(context.filesDir, "attachments").apply { mkdirs() }
        java.io.File(dir, "abc.jpg").writeText("HiveDirector")

        val send = IntentCompat.getParcelableExtra(AttachmentSharing.shareIntent(context, "abc.jpg", "image/jpeg")!!, Intent.EXTRA_INTENT, Intent::class.java)!!
        val uri = IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java)!!

        assertEquals("${context.packageName}.attachments", uri.authority)
        assertEquals("HiveDirector", uri.text())
        assertEquals(uri, AttachmentSharing.viewIntent(context, "abc.jpg", "application/pdf")!!.data)
        assertEquals(null, AttachmentSharing.shareIntent(context, "missing.jpg", "image/jpeg"))
    }
}
