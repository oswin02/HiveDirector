package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** FD-02: the unit an amount of feed is given in. */
enum class FeedUnit(override val code: String) : StableCode {
    LITRE("LITRE"),
    KILOGRAM("KILOGRAM"),
    ;

    companion object {
        fun fromCode(code: String): FeedUnit? = stableCodeOf<FeedUnit>(code)
    }
}

/** FD-01: the feeds in the order of the list. [unit] is the fixed unit of the feed (FD-02), null for [OTHER]. */
enum class FeedKind(override val code: String, val unit: FeedUnit?) : StableCode {
    SYRUP_1_1("SYRUP_1_1", FeedUnit.LITRE),
    SYRUP_3_2("SYRUP_3_2", FeedUnit.LITRE),
    INVERT_SYRUP("INVERT_SYRUP", FeedUnit.LITRE),
    FONDANT("FONDANT", FeedUnit.KILOGRAM),
    HONEY("HONEY", FeedUnit.KILOGRAM),
    POLLEN_SUBSTITUTE("POLLEN_SUBSTITUTE", FeedUnit.KILOGRAM),
    OTHER("OTHER", null),
    ;

    /** FD-02: the unit of the feed; for [OTHER] the [chosen] one, kilograms by default. */
    fun unitOr(chosen: FeedUnit?): FeedUnit = unit ?: chosen ?: FeedUnit.KILOGRAM

    companion object {
        fun fromCode(code: String): FeedKind? = stableCodeOf<FeedKind>(code)
    }
}

/** FD-04: feed given to a colony on a day. A feeding is no inspection (FD-08). */
data class Feeding(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val colonyId: UUID,
    /** Soft reference: the hive of the colony's placement on [date] (FD-05). */
    val hiveId: UUID? = null,
    val date: LocalDate,
    val feed: FeedKind,
    val unit: FeedUnit,
    /** FD-04: the product, e.g. the brand. */
    val product: String? = null,
    /** FD-04: thousandths of the [unit] (millilitres or grams), a multiple of 10; empty when not noted. */
    val amountMilli: Int? = null,
    /** Soft reference: who fed (WA-02). */
    val personId: UUID? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId

    /** FD-11: the sum of one feed in one unit. */
    data class Total(val feed: FeedKind, val unit: FeedUnit, val milli: Int)

    /** FD-11: the feedings of a calendar year, newest first, with their sums. */
    data class Year(val year: Int, val records: List<Feeding>, val totals: List<Total>)

    companion object {
        /** FD-04 */
        const val PRODUCT_MAX_LENGTH = 40

        /** FD-04: more than 0 and at most 100, with up to two decimals. */
        val AMOUNT_MILLI_RANGE = 10..100_000

        /** FD-04 */
        const val AMOUNT_MILLI_STEP = 10

        /** FD-10: the sums of the amounts dated in [year], one per unit, litres first; units without an amount are left out. */
        fun yearTotal(records: List<Feeding>, year: Int): List<Pair<FeedUnit, Int>> =
            FeedUnit.entries.mapNotNull { unit ->
                val amounts = records.filter { it.date.year == year && it.unit == unit }.mapNotNull { it.amountMilli }
                if (amounts.isEmpty()) null else unit to amounts.sum()
            }

        /** FD-11: the years newest first; the sums per feed and unit in the order of the list, litres before kilograms. */
        fun yearsOf(records: List<Feeding>): List<Year> =
            records.groupBy { it.date.year }.toSortedMap(compareByDescending { it }).map { (year, inYear) ->
                val totals = FeedKind.entries.flatMap { feed ->
                    FeedUnit.entries.mapNotNull { unit ->
                        val amounts = inYear.filter { it.feed == feed && it.unit == unit }.mapNotNull { it.amountMilli }
                        if (amounts.isEmpty()) null else Total(feed, unit, amounts.sum())
                    }
                }
                Year(year, inYear.sortedWith(compareByDescending<Feeding> { it.date }.thenByDescending { it.meta.updatedAt }), totals)
            }
    }
}
