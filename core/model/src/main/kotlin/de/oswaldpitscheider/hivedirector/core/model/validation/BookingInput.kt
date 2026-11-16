package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Values of a [Booking] (MO-01 to MO-04): the amount and the rate are already parsed with [parseEuroCents] and [parseVatPermille]. */
data class BookingInput(
    val type: BookingType,
    val date: LocalDate,
    val category: BookingCategory?,
    val subcategoryId: UUID? = null,
    val amountCents: Int,
    val vatPermille: Int? = null,
    val description: String? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, stockBookingId: UUID?, today: LocalDate): Validated<Booking> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        val category = required(category, ValidationError.CATEGORY_MISSING)
        check(this@BookingInput.category == null || this@BookingInput.category.type == type, ValidationError.CATEGORY_TYPE_MISMATCH)
        check(amountCents >= 1, ValidationError.AMOUNT_NOT_POSITIVE)
        check(amountCents <= Booking.MAX_AMOUNT_CENTS, ValidationError.AMOUNT_TOO_LARGE)
        check(vatPermille == null || vatPermille in 0..Booking.MAX_VAT_PERMILLE, ValidationError.VAT_OUT_OF_RANGE)
        check((normalizeText(description)?.length ?: 0) <= Booking.DESCRIPTION_MAX_LENGTH, ValidationError.DESCRIPTION_TOO_LONG)
        thenBuild {
            Booking(
                meta = meta,
                type = type,
                date = date,
                category = category.value,
                subcategoryId = subcategoryId,
                amountCents = amountCents,
                vatPermille = vatPermille,
                description = normalizeText(description),
                stockBookingId = stockBookingId,
                notes = normalizeText(notes),
            )
        }
    }
}

/** Values of a [BookingSubcategory] (MO-03). */
data class BookingSubcategoryInput(val category: BookingCategory, val name: String) {
    fun toEntity(meta: RecordMeta): Validated<BookingSubcategory> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@BookingSubcategoryInput.name)?.length ?: 0) <= BookingSubcategory.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        thenBuild { BookingSubcategory(meta = meta, category = category, name = name.value) }
    }
}
