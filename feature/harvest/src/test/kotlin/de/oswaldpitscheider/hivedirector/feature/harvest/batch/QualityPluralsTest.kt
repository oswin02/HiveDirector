package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

// HQ-06, HQ-07: one jar and one lab report are named in the singular, in English and in German.
@RunWith(AndroidJUnit4::class)
class QualityPluralsTest {

    private fun resources(language: String) = ApplicationProvider.getApplicationContext<Context>()
        .createConfigurationContext(Configuration().apply { setLocale(Locale.forLanguageTag(language)) }).resources

    @Test
    fun `HQ-07 a filling of one jar says jar`() {
        assertEquals("1 jar", resources("en").getQuantityString(R.plurals.harvest_filling_row_jars, 1, 1))
        assertEquals("12 jars", resources("en").getQuantityString(R.plurals.harvest_filling_row_jars, 12, 12))
        assertEquals("1 Glas", resources("de").getQuantityString(R.plurals.harvest_filling_row_jars, 1, 1))
        assertEquals("12 Gläser", resources("de").getQuantityString(R.plurals.harvest_filling_row_jars, 12, 12))
    }

    @Test
    fun `HQ-06 an analysis with one lab report says report`() {
        assertEquals("1 lab report", resources("en").getQuantityString(R.plurals.harvest_quality_reports, 1, 1))
        assertEquals("3 lab reports", resources("en").getQuantityString(R.plurals.harvest_quality_reports, 3, 3))
        assertEquals("1 Laborbericht", resources("de").getQuantityString(R.plurals.harvest_quality_reports, 1, 1))
        assertEquals("3 Laborberichte", resources("de").getQuantityString(R.plurals.harvest_quality_reports, 3, 3))
    }
}
