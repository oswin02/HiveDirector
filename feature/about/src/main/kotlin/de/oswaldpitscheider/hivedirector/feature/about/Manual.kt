package de.oswaldpitscheider.hivedirector.feature.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import java.io.File
import java.io.InputStream
import javax.inject.Inject

/** UM-01: which manual is opened. */
object ManualLanguages {
    /** The manual of [language] if there is one, else the English one, else null. */
    fun choose(language: String, available: List<String>): String? = when {
        language in available -> language
        "en" in available -> "en"
        else -> null
    }
}

/** UM-02: the manuals the app holds, one PDF per language. */
interface ManualSource {
    /** The language codes of the manuals in this version of the app. */
    fun languages(): List<String>

    fun open(language: String): InputStream
}

/** The PDFs `manual-<language>.pdf` in the assets of the app (ADR 0079). */
class AssetManualSource @Inject constructor(@param:ApplicationContext private val context: Context) : ManualSource {
    override fun languages(): List<String> =
        context.assets.list("").orEmpty().mapNotNull { Regex("manual-([a-z]{2,3})\\.pdf").matchEntire(it)?.groupValues?.get(1) }.sorted()

    override fun open(language: String): InputStream = context.assets.open("manual-$language.pdf")
}

/** What came of opening the manual. */
enum class ManualResult { Opened, NoManual, NoViewer }

/** UM-01 to UM-03: copies the manual of the app's language to the cache and hands it to a PDF viewer. */
class ManualOpener @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val source: ManualSource,
    private val log: ErrorLog,
) {
    /** The copy is read-only and replaced at every opening, so it is always the manual of the installed version (UM-02). */
    private fun copyOf(language: String): File {
        val file = File(File(context.cacheDir, "manual").apply { mkdirs() }, "manual-$language.pdf")
        file.delete()
        source.open(language).use { input -> file.outputStream().use { input.copyTo(it) } }
        file.setReadOnly()
        return file
    }

    /** The intent that shows the manual of [from]'s language, or null when this version has none; copies the file, so not for the main thread. */
    fun prepare(from: Context): Intent? {
        val phone = from.resources.configuration.locales[0].language
        val language = ManualLanguages.choose(phone, source.languages()) ?: return null
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.manual", copyOf(language))
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    /** Starts the viewer with [launch], which throws [ActivityNotFoundException] when there is none (UM-03). */
    fun show(view: Intent, launch: (Intent) -> Unit): ManualResult = try {
        launch(view)
        ManualResult.Opened
    } catch (_: ActivityNotFoundException) {
        log.problem(ErrorArea.MANUAL, "No app to open the user manual")
        ManualResult.NoViewer
    }

    fun open(from: Context, launch: (Intent) -> Unit): ManualResult = prepare(from)?.let { show(it, launch) } ?: ManualResult.NoManual
}

/** UM-02: serves the read-only copy of the manual in the cache; its own class so it never clashes with another provider. */
class ManualFileProvider : FileProvider()

@Module
@InstallIn(SingletonComponent::class)
abstract class ManualModule {
    @Binds
    abstract fun source(impl: AssetManualSource): ManualSource
}
