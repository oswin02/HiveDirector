package de.oswaldpitscheider.hivedirector.feature.logbook

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.calculation.Csv
import de.oswaldpitscheider.hivedirector.core.model.calculation.TripCsv
import de.oswaldpitscheider.hivedirector.core.model.calculation.TripTotals
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VehicleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import de.oswaldpitscheider.hivedirector.core.ui.pdf.TextPagePdf
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

/** The CSV or PDF file of the trips of a year in the app's cache (VL-08), with the names of persons, vehicles and apiaries. */
internal class FileTripExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val persons: PersonRepository,
    private val vehicles: VehicleRepository,
    private val apiaries: ApiaryRepository,
    private val log: ErrorLog,
) : TripExporter {

    override suspend fun export(trips: List<Trip>, year: Int, format: TripFormat): String? = withContext(Dispatchers.IO) {
        try {
            val people = persons.observeAll().first().associate { it.meta.id to it.name }
            val cars = vehicles.observeAll().first().associate { it.meta.id to it.name }
            val places = apiaries.observeAll().first().associate { it.meta.id to it.name }
            val person = { id: UUID -> people[id] ?: context.getString(R.string.logbook_unknown_person) }
            val vehicle = { id: UUID -> cars[id] ?: context.getString(R.string.logbook_unknown_vehicle) }
            val apiary = { id: UUID -> places[id] ?: context.getString(R.string.logbook_unknown_apiary) }
            val dir = File(context.cacheDir, "logbook").apply { mkdirs() }
            val file = File(dir, "logbook-$year.${if (format == TripFormat.CSV) "csv" else "pdf"}")
            when (format) {
                TripFormat.CSV -> {
                    val header = listOf(
                        R.string.logbook_csv_date, R.string.logbook_csv_person, R.string.logbook_csv_vehicle, R.string.logbook_csv_from, R.string.logbook_csv_to,
                        R.string.logbook_csv_purpose, R.string.logbook_csv_start, R.string.logbook_csv_end, R.string.logbook_csv_km,
                    ).map(context::getString)
                    // A byte order mark lets a spreadsheet read the umlauts of the names right.
                    file.writeBytes(Csv.fileBytes(TripCsv.of(header, trips, person, vehicle, apiary, context.getString(R.string.logbook_place_home))))
                }
                TripFormat.PDF -> {
                    val home = context.getString(R.string.logbook_place_home)
                    val rows = trips.sortedBy { it.date }.map { trip ->
                        listOf(
                            trip.date.toString(), person(trip.personId), vehicle(trip.vehicleId),
                            TripCsv.place(trip.fromHome, home, trip.fromApiaryId, trip.fromText, apiary),
                            TripCsv.place(trip.toHome, home, trip.toApiaryId, trip.toText, apiary),
                            trip.purpose.orEmpty(), trip.distanceKm.toString(),
                        )
                    }
                    val header = listOf(R.string.logbook_csv_date, R.string.logbook_csv_person, R.string.logbook_csv_vehicle, R.string.logbook_csv_from, R.string.logbook_csv_to, R.string.logbook_csv_purpose, R.string.logbook_csv_km)
                        .map(context::getString)
                    val totals = TripTotals.of(trips)
                    val lines = listOf(context.getString(R.string.logbook_total, totals.km)) +
                        totals.byVehicle.map { (id, km) -> vehicle(id) + ": " + context.getString(R.string.logbook_km, km) }
                    val pages = TripPdfPages.of(context.getString(R.string.logbook_pdf_title, year), context.getString(R.string.logbook_disclaimer), header, rows, lines, TextPagePdf.LINES_PER_PAGE)
                    TextPagePdf.write(file, pages)
                }
            }
            log.step(Steps.TRIPS_EXPORTED)
            file.absolutePath
        } catch (e: IOException) {
            log.error(ErrorArea.LOGBOOK, e)
            null
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal interface LogbookFeatureModule {
    @Binds
    fun exporter(impl: FileTripExporter): TripExporter
}
