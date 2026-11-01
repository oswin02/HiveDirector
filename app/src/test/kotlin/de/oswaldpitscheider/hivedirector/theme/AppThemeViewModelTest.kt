package de.oswaldpitscheider.hivedirector.theme

import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class AppThemeViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val settings = FakeSettingsRepository()

    @Test
    fun `LF-01 the app uses the honey colours until wallpaper colours are switched on`() {
        val vm = AppThemeViewModel(settings)
        assertFalse(vm.wallpaperColours.value)

        settings.wallpaperColours.value = true

        assertTrue(vm.wallpaperColours.value)
    }
}
