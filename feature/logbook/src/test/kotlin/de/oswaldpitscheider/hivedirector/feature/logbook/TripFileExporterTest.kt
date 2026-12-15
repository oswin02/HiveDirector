package de.oswaldpitscheider.hivedirector.feature.logbook

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeVehicleRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.vehicle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

// VL-08: the CSV file of the trips of a year. The PDF is written by the device; its pages are tested in TripPdfPagesTest.
@RunWith(AndroidJUnit4::class)
class TripFileExporterTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val hans = person("Hans")
    private val pickup = vehicle("Pickup")
    private val linde = apiary("Linde")
    private val log = FakeErrorLog()
    private val exporter = FileTripExporter(
        context,
        FakePersonRepository().apply { persons.value = listOf(hans) },
        FakeVehicleRepository().apply { vehicles.value = listOf(pickup) },
        FakeApiaryRepository().apply { apiaries.value = listOf(linde) },
        log,
    )

    private fun trip(date: String, km: Int, from: java.util.UUID? = null) =
        Trip(testMeta(), hans.meta.id, pickup.meta.id, LocalDate.parse(date), km, fromApiaryId = from, toText = "Markt, Bozen", purpose = "Verkauf")

    @Test
    fun `VL-08 the CSV file of a year has a byte order mark, the header in the app language and the names`() = runBlocking {
        val address = exporter.export(listOf(trip("2026-08-02", 12, linde.meta.id)), 2026, TripFormat.CSV)!!

        val file = File(address)
        assertEquals("logbook-2026.csv", file.name)
        assertEquals("logbook", file.parentFile!!.name)
        val text = file.readText()
        assertTrue(text.startsWith("﻿"))
        val lines = text.removePrefix("﻿").lines()
        assertEquals("Date,Person,Vehicle,From,To,Purpose,Start reading,End reading,Kilometres", lines[0])
        assertEquals("2026-08-02,Hans,Pickup,Linde,\"Markt, Bozen\",Verkauf,,,12", lines[1])
        assertEquals(listOf(Steps.TRIPS_EXPORTED), log.steps)
    }

    @Test
    fun `VL-10 the CSV file shows Home`() = runBlocking {
        val text = File(exporter.export(listOf(trip("2026-08-02", 12).copy(fromHome = true)), 2026, TripFormat.CSV)!!).readText()

        assertTrue(text.contains("Pickup,Home,"))
    }

    @Test
    fun `VL-08 trips of a vehicle or person that is not known get a placeholder name`() = runBlocking {
        val stranger = Trip(testMeta(), java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), LocalDate.parse("2026-01-01"), 3)

        val text = File(exporter.export(listOf(stranger), 2026, TripFormat.CSV)!!).readText()

        assertTrue(text.contains("Unknown person,Unknown vehicle"))
    }
}
