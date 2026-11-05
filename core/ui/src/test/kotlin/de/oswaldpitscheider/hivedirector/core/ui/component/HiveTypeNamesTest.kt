package de.oswaldpitscheider.hivedirector.core.ui.component

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class HiveTypeNamesTest {

    private fun names(): List<String> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return HiveType.entries.map { context.getString(it.nameRes()) }
    }

    @Test
    fun `HT-02 the predefined types are shown in English`() {
        assertEquals(listOf("Dadant", "Zander", "Deutsch Normalmaß", "Langstroth", "Nucleus box", "Mating nuc"), names())
    }

    @Test
    @Config(qualifiers = "de")
    fun `HT-02 the predefined types are shown in German`() {
        assertEquals(listOf("Dadant", "Zander", "Deutsch Normalmaß", "Langstroth", "Ablegerkasten", "Begattungskästchen"), names())
    }
}
