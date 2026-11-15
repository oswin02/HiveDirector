package de.oswaldpitscheider.hivedirector.feature.harvest.book

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.calculation.QualityBookReport
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.ui.pdf.TextPagePdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

/** The PDF of the operation book of a year in the app's cache (HQ-11), with the names of persons, apiaries and colonies. */
internal class FileQualityBookExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val persons: PersonRepository,
    private val apiaries: ApiaryRepository,
    private val colonies: ColonyRepository,
    private val log: ErrorLog,
) : QualityBookExporter {

    override suspend fun export(report: QualityBookReport): String? = withContext(Dispatchers.IO) {
        try {
            val people = persons.observeAll().first().associate { it.meta.id to it.name }
            val places = apiaries.observeAll().first().associate { it.meta.id to it.name }
            val names = colonies.observeDisplayNames().first()
            val lines = QualityBookLines.of(report, AndroidBookContext(context, people, places, names))
            val file = File(File(context.cacheDir, "qualitybook").apply { mkdirs() }, "operation-book-${report.year}.pdf")
            QualityBookPdf.write(file, QualityBookLines.pages(lines, TextPagePdf.LINES_PER_PAGE))
            log.step(Steps.QUALITY_BOOK_EXPORTED)
            file.absolutePath
        } catch (e: IOException) {
            log.error(ErrorArea.HARVEST, e)
            null
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal interface QualityBookModule {
    @Binds
    fun exporter(impl: FileQualityBookExporter): QualityBookExporter
}
