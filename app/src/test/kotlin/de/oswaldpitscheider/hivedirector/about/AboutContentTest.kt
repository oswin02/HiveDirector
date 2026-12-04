package de.oswaldpitscheider.hivedirector.about

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.feature.about.AboutSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.about.R as AboutR

/** The about content as the app ships it: the generated license resource and library list (AB-02–AB-05, ER-07). */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class AboutContentTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var source: AboutSource

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun `AB-02 the version is the installed version name`() {
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).versionName

        assertTrue(source.versionName().isNotBlank())
        assertEquals(installed, source.versionName())
    }

    @Test
    fun `AB-03 the license is word for word the repository's LICENSE file`() {
        assertEquals(File("../LICENSE").readText(), source.licenseText())
    }

    @Test
    fun `AB-04 the generated list names the app's libraries with their licenses and license texts`() {
        val libraries = source.libraries()
        val room = libraries.single { it.name.contains("Room", ignoreCase = true) && it.name.contains("Runtime", ignoreCase = true) }

        assertTrue(libraries.size > 20)
        assertTrue(room.licenses.any { it.name.contains("Apache") && !it.text.isNullOrBlank() })
    }

    @Test
    fun `AB-05 the privacy note names the backup, the camera and ML Kit in both languages`() {
        val english = localized(Locale.ENGLISH).getString(AboutR.string.about_privacy)
        val german = localized(Locale.GERMAN).getString(AboutR.string.about_privacy)

        listOf("account", "backup", "camera", "ML Kit", "no images").forEach { assertTrue(it, english.contains(it, ignoreCase = true)) }
        listOf("Konto", "Sicherung", "Kamera", "ML Kit", "keine Bilder").forEach { assertTrue(it, german.contains(it)) }
    }

    @Test
    fun `ER-07 the privacy note and the privacy policy tell about the error log in both languages`() {
        val english = localized(Locale.ENGLISH).getString(AboutR.string.about_privacy)
        val german = localized(Locale.GERMAN).getString(AboutR.string.about_privacy)
        val policy = File("../PRIVACY.md").readText()

        assertTrue(english, english.contains("error report"))
        assertTrue(german, german.contains("Fehlerbericht"))
        listOf("### Fehlerprotokoll", "### Error log", "nur, wenn du", "only when you share").forEach { assertTrue(it, policy.contains(it)) }
    }

    @Test
    fun `AL-14 the privacy note and the privacy policy tell about the position and the look-up of a shared short link`() {
        val english = localized(Locale.ENGLISH).getString(AboutR.string.about_privacy)
        val german = localized(Locale.GERMAN).getString(AboutR.string.about_privacy)
        val policy = File("../PRIVACY.md").readText()

        listOf("location", "Use current position", "never in the background", "sync folder").forEach { assertTrue(it, english.contains(it)) }
        listOf("Standort", "Aktuelle Position verwenden", "nie im Hintergrund", "Sync-Ordner").forEach { assertTrue(it, german.contains(it)) }
        listOf("### Standort", "### Location", "nie im Hintergrund", "never in the background", "sendet den Standort an niemanden", "sends the location to nobody")
            .forEach { assertTrue(it, policy.contains(it)) }
        // AL-05, AL-14: a shared Google Maps short link is looked up at Google.
        assertTrue(english, english.contains("Google Maps short link") && english.contains("internet address"))
        assertTrue(german, german.contains("Google-Maps-Kurzlink") && german.contains("Internetadresse"))
        listOf("maps.app.goo.gl", "Google sieht dabei die IP-Adresse", "Google sees your phone's IP address").forEach { assertTrue(it, policy.contains(it)) }
    }

    @Test
    fun `GD-19 the privacy note and the privacy policy tell about the weather data from the Open Data Hub`() {
        val english = localized(Locale.ENGLISH).getString(AboutR.string.about_privacy)
        val german = localized(Locale.GERMAN).getString(AboutR.string.about_privacy)
        val policy = File("../PRIVACY.md").readText()

        listOf("Open Data Hub", "weather stations", "internet address", "codes of the stations").forEach { assertTrue(it, english.contains(it)) }
        listOf("Open Data Hub", "Wetterstationen", "Internetadresse", "Kennungen der Stationen").forEach { assertTrue(it, german.contains(it)) }
        listOf("### Wetterdaten", "### Weather data", "Open Data Hub", "mobility.api.opendatahub.com").forEach { assertTrue(it, policy.contains(it)) }
    }

    @Test
    fun `AC-15 the privacy note and the privacy policy tell where names and numbers of third persons are kept and who is responsible`() {
        val english = localized(Locale.ENGLISH).getString(AboutR.string.about_privacy)
        val german = localized(Locale.GERMAN).getString(AboutR.string.about_privacy)
        val policy = File("../PRIVACY.md").readText()

        listOf("phone numbers of other people", "nowhere else", "right to keep them").forEach { assertTrue(it, english.contains(it)) }
        listOf("Telefonnummern anderer Personen", "nirgends sonst", "Recht hast, sie aufzubewahren").forEach { assertTrue(it, german.contains(it)) }
        listOf("### Kontakte der Bienenstände", "### Contacts of the apiaries", "nirgends sonst", "nowhere else").forEach { assertTrue(it, policy.contains(it)) }
    }

    @Test
    fun `RS-23 AC-15 the privacy note and the privacy policy cover the warden of a mating station`() {
        val english = localized(Locale.ENGLISH).getString(AboutR.string.about_privacy)
        val german = localized(Locale.GERMAN).getString(AboutR.string.about_privacy)
        val policy = File("../PRIVACY.md").readText()

        assertTrue(english, english.contains("warden of a mating station"))
        assertTrue(german, german.contains("Leitung einer Belegstelle"))
        listOf("warden of a mating station", "Leitung einer Belegstelle").forEach { assertTrue(it, policy.contains(it)) }
    }

    private fun localized(locale: Locale): Context =
        context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(locale) })
}
