package de.oswaldpitscheider.hivedirector.feature.about

import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class AboutViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val room = ThirdPartyLibrary("Room", "2.8.5", listOf(LibraryLicense("Apache License 2.0", "Apache text")))
    private val zxing = ThirdPartyLibrary("ZXing Core", "3.5.4", listOf(LibraryLicense("Apache License 2.0", null)))
    private val activity = ThirdPartyLibrary("activity-compose", "1.13.0", emptyList())

    private val source = object : AboutSource {
        override fun versionName() = "0.8.0"
        override fun licenseText() = "HiveDirector – Proprietary License"
        override fun libraries() = listOf(zxing, room, activity)
    }

    @Test
    fun `AB-02 AB-03 and AB-04 the screen shows the version, the license and the libraries sorted by name`() = runTest {
        AboutViewModel(source).state.test {
            var state = awaitItem()
            while (state.loading) state = awaitItem()

            assertEquals("0.8.0", state.versionName)
            assertEquals("HiveDirector – Proprietary License", state.licenseText)
            assertEquals(listOf(activity, room, zxing), state.libraries)
        }
    }
}
