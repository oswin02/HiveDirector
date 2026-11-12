package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// TR-04: the register of one year.
class TreatmentRegisterTest {

    private val colonyId = UUID(0, 1)
    private val personId = UUID(0, 2)
    private val today = LocalDate.of(2026, 11, 12)

    private fun purchase(product: String, date: String, batch: String? = null, supplier: String? = null) =
        MedicinePurchase(testMeta(), product, batchNumber = batch, purchasedOn = LocalDate.parse(date), supplier = supplier)

    private fun treatment(date: String, product: String = "Oxalsäure", purchase: MedicinePurchase? = null, person: UUID? = null) =
        Treatment(testMeta(), colonyId, LocalDate.parse(date), null, product, "50 ml", 0, null, person, purchase?.meta?.id)

    @Test
    fun `TR-04 a year holds the treatments and purchases of that year, oldest first`() {
        val a = treatment("2026-08-01")
        val b = treatment("2026-03-05")
        val old = treatment("2025-12-31")
        val p1 = purchase("Neu", "2026-07-20")
        val p2 = purchase("Früh", "2026-02-01")
        val p3 = purchase("Letztes Jahr", "2025-06-01")

        val year = TreatmentRegister.ofYear(2026, listOf(a, old, b), listOf(p1, p3, p2), emptyMap(), emptyMap(), emptyMap())

        assertEquals(listOf(b, a), year.treatments.map { it.treatment })
        assertEquals(listOf(p2, p1), year.purchases.map { it.purchase })
    }

    @Test
    fun `TR-04 a treatment shows batch and supplier of its purchase, one without a purchase shows none`() {
        val oxalic = purchase("Oxalsäure 3,5 %", "2026-06-01", batch = "B-17", supplier = "Huber")
        val withPurchase = treatment("2026-07-01", purchase = oxalic)
        val without = treatment("2026-07-02")

        val rows = TreatmentRegister.ofYear(2026, listOf(withPurchase, without), listOf(oxalic), emptyMap(), emptyMap(), emptyMap()).treatments

        assertEquals(listOf("B-17", "Huber"), listOf(rows[0].purchase?.batchNumber, rows[0].purchase?.supplier))
        assertNull(rows[1].purchase)
    }

    @Test
    fun `TR-07 a treatment that names a purchase that is gone shows no purchase`() {
        val gone = purchase("Weg", "2026-06-01")

        val rows = TreatmentRegister.ofYear(2026, listOf(treatment("2026-07-01", purchase = gone)), emptyList(), emptyMap(), emptyMap(), emptyMap()).treatments

        assertNull(rows.single().purchase)
    }

    @Test
    fun `TR-04 the rows carry the names of colony and person and the number of receipts`() {
        val p = purchase("Ameisensäure", "2026-05-01")
        val t = treatment("2026-07-01", person = personId)

        val year = TreatmentRegister.ofYear(2026, listOf(t), listOf(p), mapOf(p.meta.id to 2), mapOf(colonyId to "Linde"), mapOf(personId to "Hans"))

        assertEquals(listOf("Linde", "Hans"), listOf(year.treatments.single().colonyName, year.treatments.single().personName))
        assertEquals(2, year.purchases.single().receipts)
    }

    @Test
    fun `TR-04 the years to choose from are those with entries and the current one, newest first`() {
        val years = TreatmentRegister.years(
            treatments = listOf(treatment("2024-06-01"), treatment("2026-06-01")),
            purchases = listOf(purchase("X", "2025-01-01")),
            today = today,
        )

        assertEquals(listOf(2026, 2025, 2024), years)
    }

    @Test
    fun `TR-04 without entries the current year is the only one`() {
        assertEquals(listOf(2026), TreatmentRegister.years(emptyList(), emptyList(), today))
    }

    @Test
    fun `TR-04 the current year is offered even when only older years have entries`() {
        assertEquals(listOf(2026, 2024), TreatmentRegister.years(listOf(treatment("2024-06-01")), emptyList(), today))
    }
}
