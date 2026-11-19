package de.oswaldpitscheider.hivedirector.feature.about

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File

// UM-01 to UM-03: the manual of the app's language is copied to the cache and opened with a PDF viewer.
@RunWith(AndroidJUnit4::class)
class ManualOpenerTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val log = FakeErrorLog()
    private val launched = mutableListOf<Intent>()

    /** The folders of a FileProvider are kept for the whole process; Robolectric gives every test a new data folder. */
    @Before
    @After
    fun forgetProviderFolders() {
        FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.let { (it.get(null) as MutableMap<*, *>).clear() }
    }

    private fun source(vararg languages: String, content: String = "PDF") = object : ManualSource {
        override fun languages() = languages.toList()
        override fun open(language: String) = ByteArrayInputStream("$content-$language".encodeToByteArray())
    }

    private fun opener(source: ManualSource) = ManualOpener(context, source, log)

    private fun ManualOpener.openWith(launch: (Intent) -> Unit = { launched += it }) = open(context, launch)

    private fun Intent.text(): String = context.contentResolver.openInputStream(data!!)!!.use { it.readBytes().decodeToString() }

    @Test
    @Config(qualifiers = "de")
    fun `UM-01 the manual of the language of the app is opened as a PDF`() {
        val result = opener(source("de", "en")).openWith()

        assertEquals(ManualResult.Opened, result)
        val view = launched.single()
        assertEquals(Intent.ACTION_VIEW, view.action)
        assertEquals("application/pdf", view.type)
        assertEquals("${context.packageName}.manual", view.data!!.authority)
        assertEquals("PDF-de", view.text())
    }

    @Test
    @Config(qualifiers = "fr")
    fun `UM-01 a language without a manual opens the English one`() {
        opener(source("de", "en")).openWith()

        assertEquals("PDF-en", launched.single().text())
    }

    @Test
    fun `UM-01 a version without a manual says so and opens nothing`() {
        val result = opener(source()).openWith()

        assertEquals(ManualResult.NoManual, result)
        assertTrue(launched.isEmpty())
    }

    @Test
    fun `UM-02 the copy in the cache is read-only and replaced by the next opening`() {
        opener(source("en", content = "OLD")).openWith()
        val file = File(context.cacheDir, "manual/manual-en.pdf")
        assertFalse(file.canWrite())

        opener(source("en", content = "NEW")).openWith()

        assertEquals("NEW-en", file.readText())
    }

    @Test
    fun `UM-03 a phone without a PDF viewer gets a result for the message and the log a problem`() {
        val result = opener(source("en")).openWith { throw ActivityNotFoundException() }

        assertEquals(ManualResult.NoViewer, result)
        assertEquals(listOf(ErrorArea.MANUAL), log.problems.map { it.first })
        assertFalse(log.problems.single().second.contains("manual-en"))
    }
}
