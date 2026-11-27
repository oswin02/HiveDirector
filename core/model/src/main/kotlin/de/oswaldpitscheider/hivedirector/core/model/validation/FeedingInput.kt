package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [Feeding]. The hive is not entered: the repository determines it from the placements (FD-05). */
data class FeedingInput(
    val colonyId: UUID,
    val date: LocalDate,
    val feed: FeedKind? = null,
    /** FD-02: only read for [FeedKind.OTHER]. */
    val unit: FeedUnit? = null,
    val product: String? = null,
    val amountMilli: Int? = null,
    val personId: UUID? = null,
    val notes: String? = null,
) {
    /** [hiveId] is the hive of the colony's placement on [date] (FD-05). */
    fun toEntity(meta: RecordMeta, today: LocalDate, hiveId: UUID?): Validated<Feeding> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        val feed = required(feed, ValidationError.FEED_MISSING)
        val product = normalizeText(product)
        check((product?.length ?: 0) <= Feeding.PRODUCT_MAX_LENGTH, ValidationError.FEEDING_PRODUCT_TOO_LONG)
        check(
            amountMilli == null || (amountMilli in Feeding.AMOUNT_MILLI_RANGE && amountMilli % Feeding.AMOUNT_MILLI_STEP == 0),
            ValidationError.FEEDING_AMOUNT_INVALID,
        )
        thenBuild {
            Feeding(meta, colonyId, hiveId, date, feed.value, feed.value.unitOr(unit), product, amountMilli, personId, normalizeText(notes))
        }
    }

    companion object {
        /** FD-04: a new feeding starts today without a feed. */
        fun new(colonyId: UUID, today: LocalDate) = FeedingInput(colonyId = colonyId, date = today)

        /** FD-06: the days from the feeding to the task to feed again. */
        val REMIND_DAYS = 1..60

        /** FD-06 */
        const val DEFAULT_REMIND_DAYS = 7
    }
}
