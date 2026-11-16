package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [StockBooking] (ST-05): [quantityMilli] is signed, in thousandths of the item's unit. */
data class StockBookingInput(
    val itemId: UUID,
    val date: LocalDate,
    val quantityMilli: Int,
    val reason: StockReason,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, unit: StockUnit, today: LocalDate): Validated<StockBooking> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check(quantityMilli != 0, ValidationError.QUANTITY_ZERO)
        check(unit != StockUnit.PIECE || quantityMilli % 1000 == 0, ValidationError.QUANTITY_NOT_WHOLE)
        thenBuild { StockBooking(meta = meta, itemId = itemId, date = date, quantityMilli = quantityMilli, reason = reason, notes = normalizeText(notes)) }
    }
}
