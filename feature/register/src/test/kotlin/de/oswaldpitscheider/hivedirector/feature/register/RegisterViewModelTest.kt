package de.oswaldpitscheider.hivedirector.feature.register

import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeMedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterYear
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

// TR-04: the register of a year.
class RegisterViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val treatments = FakeTreatmentRepository()
    private val purchases = FakeMedicinePurchaseRepository()
    private val attachments = FakeAttachmentRepository()
    private val colonies = FakeColonyRepository()
    private val persons = FakePersonRepository()
    private val linde = colony("Linde").also { colonies.colonies.value = listOf(it) }

    private class FakeExporter : RegisterExporter {
        val exported = mutableListOf<RegisterYear>()
        var address: String? = "content://register/2026.pdf"

        override suspend fun export(year: RegisterYear): String? {
            exported += year
            return address
        }
    }

    private val exporter = FakeExporter()

    private fun registerOf() = RegisterViewModel(treatments, purchases, attachments, colonies, persons, exporter, TEST_CLOCK, TEST_ZONE)

    private fun purchase(product: String, date: String) = MedicinePurchase(testMeta(), product, purchasedOn = LocalDate.parse(date))

    @Test
    fun `TR-04 the register opens on the current year with its treatments and purchases`() {
        val now = treatment(linde, "2026-08-01", 0)
        val old = treatment(linde, "2025-08-01", 0)
        treatments.treatments.value = listOf(now, old)
        purchases.purchases.value = listOf(purchase("Neu", "2026-07-01"), purchase("Alt", "2025-07-01"))

        val state = registerOf().state.value

        assertFalse(state.loading)
        assertEquals(2026, state.year)
        assertEquals(listOf(now), state.data.treatments.map { it.treatment })
        assertEquals(listOf("Neu"), state.data.purchases.map { it.purchase.product })
        assertFalse(state.canGoNext)
    }

    @Test
    fun `TR-04 the year can be changed, and the colony shows by its name`() {
        val old = treatment(linde, "2025-08-01", 0)
        treatments.treatments.value = listOf(old)
        val register = registerOf()

        register.previous()

        assertEquals(2025, register.state.value.year)
        assertEquals(listOf(old), register.state.value.data.treatments.map { it.treatment })
        assertEquals("Linde", register.state.value.data.treatments.single().colonyName)
        assertTrue(register.state.value.canGoNext)
        register.next()
        register.next()
        assertEquals(2026, register.state.value.year)
    }

    @Test
    fun `TR-04 a treatment shows the batch of the purchase it names`() {
        val oxalic = MedicinePurchase(testMeta(), "Oxalsäure", batchNumber = "B-17", purchasedOn = LocalDate.parse("2026-06-01"))
        purchases.purchases.value = listOf(oxalic)
        treatments.treatments.value = listOf(treatment(linde, "2026-08-01", 0).copy(purchaseId = oxalic.meta.id))

        assertEquals("B-17", registerOf().state.value.data.treatments.single().purchase?.batchNumber)
    }

    @Test
    fun `TR-04 the person of a treatment shows by name`() {
        val hans = person("Hans").also { persons.persons.value = listOf(it) }
        treatments.treatments.value = listOf(treatment(linde, "2026-08-01", 0).copy(personId = hans.meta.id))

        assertEquals("Hans", registerOf().state.value.data.treatments.single().personName)
    }

    @Test
    fun `TR-05 the export makes the PDF of the chosen year and hands its address over once`() {
        treatments.treatments.value = listOf(treatment(linde, "2025-08-01", 0))
        val register = registerOf()
        register.previous()

        register.export()

        assertEquals(listOf(2025), exporter.exported.map { it.year })
        assertEquals("content://register/2026.pdf", register.state.value.exported)
        assertFalse(register.state.value.exporting)
        register.exportShown()
        assertNull(register.state.value.exported)
    }

    @Test
    fun `TR-05 a PDF that could not be made says so`() {
        exporter.address = null
        val register = registerOf()

        register.export()

        assertTrue(register.state.value.exportFailed)
        assertNull(register.state.value.exported)
        register.exportShown()
        assertFalse(register.state.value.exportFailed)
    }
}
