package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ScannerConsentViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val settings = FakeSettingsRepository()

    @Test
    fun `QR-55 without an answer the consent is not given`() {
        val vm = ScannerConsentViewModel(settings)

        assertEquals(false, vm.agreed.value)
    }

    @Test
    fun `QR-55 agreeing saves the consent`() {
        val vm = ScannerConsentViewModel(settings)

        vm.agree()

        assertTrue(settings.scannerConsent.value)
        assertEquals(true, vm.agreed.value)
    }

    @Test
    fun `QR-56 a consent withdrawn in the settings shows at once`() {
        settings.scannerConsent.value = true
        val vm = ScannerConsentViewModel(settings)
        assertEquals(true, vm.agreed.value)

        settings.scannerConsent.value = false

        assertEquals(false, vm.agreed.value)
    }
}
