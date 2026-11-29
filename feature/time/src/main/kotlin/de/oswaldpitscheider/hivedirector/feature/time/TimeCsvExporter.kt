package de.oswaldpitscheider.hivedirector.feature.time

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.calculation.Csv
import de.oswaldpitscheider.hivedirector.core.model.calculation.TimeCsv
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

/** The CSV file of the working time in the app's cache (TT-07), with the names of persons, apiaries and colonies. */
internal class CsvTimeExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val persons: PersonRepository,
    private val apiaries: ApiaryRepository,
    private val colonies: ColonyRepository,
    private val log: ErrorLog,
) : TimeExporter {

    override suspend fun export(entries: List<TimeEntry>, name: String): String? = withContext(Dispatchers.IO) {
        try {
            val people = persons.observeAll().first().associate { it.meta.id to it.name }
            val places = apiaries.observeAll().first().associate { it.meta.id to it.name }
            val colonyNames = colonies.observeDisplayNames().first()
            val header = listOf(R.string.time_csv_date, R.string.time_csv_person, R.string.time_csv_activity, R.string.time_csv_apiary, R.string.time_csv_colony, R.string.time_csv_minutes, R.string.time_csv_hours, R.string.time_csv_notes).map(context::getString)
            val text = TimeCsv.of(
                header, entries,
                person = { people[it] ?: context.getString(R.string.time_unknown_person) },
                activity = { context.getString(activityLabel(it)) },
                apiary = { places[it] ?: context.getString(R.string.time_unknown_apiary) },
                colony = { colonyNames[it] ?: context.getString(R.string.time_unknown_colony) },
            )
            val dir = File(context.cacheDir, "time").apply { mkdirs() }
            val file = File(dir, "$name.csv")
            // A byte order mark lets a spreadsheet read the umlauts of the names right.
            file.writeBytes(Csv.fileBytes(text))
            log.step(Steps.HOURS_EXPORTED)
            file.absolutePath
        } catch (e: IOException) {
            log.error(ErrorArea.TIME, e)
            null
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal interface TimeFeatureModule {
    @Binds
    fun exporter(impl: CsvTimeExporter): TimeExporter
}
