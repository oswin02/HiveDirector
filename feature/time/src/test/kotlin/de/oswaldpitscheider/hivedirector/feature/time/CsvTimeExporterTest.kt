package de.oswaldpitscheider.hivedirector.feature.time

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

// TT-07: the CSV file of the working time.
@RunWith(AndroidJUnit4::class)
class CsvTimeExporterTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val hans = person("Hans")
    private val linde = apiary("Linde")
    private val log = FakeErrorLog()
    private val exporter = CsvTimeExporter(
        context,
        FakePersonRepository().apply { persons.value = listOf(hans) },
        FakeApiaryRepository().apply { apiaries.value = listOf(linde) },
        FakeColonyRepository(),
        log,
    )

    @Test
    fun `TT-07 the CSV file has a byte order mark, the header in the app language and the names`() = runBlocking {
        val entry = TimeEntry(testMeta(), hans.meta.id, LocalDate.parse("2026-08-01"), 135, ActivityType.INSPECTION, apiaryId = linde.meta.id)

        val file = File(exporter.export(listOf(entry), "hours-2026-08")!!)

        assertEquals("hours-2026-08.csv", file.name)
        assertEquals("time", file.parentFile!!.name)
        val text = file.readText()
        assertTrue(text.startsWith("﻿"))
        val lines = text.removePrefix("﻿").lines()
        assertEquals("Date,Person,Activity,Apiary,Colony,Minutes,Hours,Notes", lines[0])
        assertEquals("2026-08-01,Hans,Inspection,Linde,,135,2.25,", lines[1])
        assertEquals(listOf(Steps.HOURS_EXPORTED), log.steps)
    }
}
