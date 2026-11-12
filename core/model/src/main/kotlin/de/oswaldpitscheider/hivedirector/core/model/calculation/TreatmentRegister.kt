package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate
import java.util.UUID

/** A treatment in the register with the purchase it names; [purchase] is null without one, or when it is gone (TR-07). */
data class RegisterTreatmentRow(
    val treatment: Treatment,
    val colonyName: String?,
    val personName: String?,
    val purchase: MedicinePurchase?,
)

data class RegisterPurchaseRow(val purchase: MedicinePurchase, val receipts: Int)

/** One year of the register: the measures against varroa (treatments) and the purchases of medicines. */
data class RegisterYear(val year: Int, val treatments: List<RegisterTreatmentRow>, val purchases: List<RegisterPurchaseRow>)

/** TR-04: the treatment register of a year, from the records, nothing is stored. Oldest entry first, like a ledger. */
object TreatmentRegister {

    fun ofYear(
        year: Int,
        treatments: List<Treatment>,
        purchases: List<MedicinePurchase>,
        receiptCounts: Map<UUID, Int>,
        colonyNames: Map<UUID, String>,
        personNames: Map<UUID, String>,
    ): RegisterYear {
        val byId = purchases.associateBy { it.meta.id }
        return RegisterYear(
            year = year,
            treatments = treatments.filter { it.date.year == year }.sortedWith(compareBy({ it.date }, { it.meta.updatedAt })).map {
                RegisterTreatmentRow(it, colonyNames[it.colonyId], it.personId?.let(personNames::get), it.purchaseId?.let(byId::get))
            },
            purchases = purchases.filter { it.purchasedOn.year == year }.sortedWith(compareBy({ it.purchasedOn }, { it.meta.updatedAt })).map {
                RegisterPurchaseRow(it, receiptCounts[it.meta.id] ?: 0)
            },
        )
    }

    /** The years to choose from: those with entries and the current one, newest first. */
    fun years(treatments: List<Treatment>, purchases: List<MedicinePurchase>, today: LocalDate): List<Int> =
        (treatments.map { it.date.year } + purchases.map { it.purchasedOn.year } + today.year).distinct().sortedDescending()
}
