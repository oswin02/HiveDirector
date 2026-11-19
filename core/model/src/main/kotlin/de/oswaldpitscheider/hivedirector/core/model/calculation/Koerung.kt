package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungTrait
import kotlin.math.round

/** Where a limit comes from; the app names it next to the limit (KO-03). */
enum class KoerungSource {
    /** The Zuchtrichtlinien of the DIB for the Carnica. */
    DIB,

    /** The breeding guide. */
    GUIDE,
}

/** KO-03: at most [maxPercent] of the counted individuals of the trait may fall into [count]. */
data class KoerungLimit(val count: KoerungCount, val maxPercent: Int, val source: KoerungSource)

/** KO-04: the share of one class of a trait, in percent to one place, of the [counted] individuals of the trait. */
data class KoerungShare(val count: KoerungCount, val counted: Int, val percent: Double)

/** KO-03: a class with a limit, checked. */
data class KoerungCheck(val count: KoerungCount, val percent: Double, val maxPercent: Int, val source: KoerungSource, val within: Boolean)

/**
 * KO-03: the limits of the Körung in one place, so that the rules of the Südtiroler Imkerbund can replace them.
 * They apply to the workers; the shell marks of the drones have none (open questions, EXT-15).
 */
object KoerungLimits {
    val ALL: List<KoerungLimit> = listOf(
        KoerungLimit(KoerungCount.HAIR_MEDIUM, 30, KoerungSource.DIB),
        KoerungLimit(KoerungCount.HAIR_LONG, 0, KoerungSource.DIB),
        KoerungLimit(KoerungCount.FELT_EQUAL, 50, KoerungSource.DIB),
        KoerungLimit(KoerungCount.FELT_NARROW, 0, KoerungSource.DIB),
        KoerungLimit(KoerungCount.WORKER_MARK_E, 30, KoerungSource.GUIDE),
        KoerungLimit(KoerungCount.WORKER_MARK_R, 0, KoerungSource.GUIDE),
        // 100 % grey: no other colour.
        KoerungLimit(KoerungCount.COLOUR_YELLOW, 0, KoerungSource.GUIDE),
        KoerungLimit(KoerungCount.COLOUR_BROWN, 0, KoerungSource.GUIDE),
        KoerungLimit(KoerungCount.COLOUR_BLACK, 0, KoerungSource.GUIDE),
    )

    fun of(count: KoerungCount): KoerungLimit? = ALL.firstOrNull { it.count == count }
}

object Koerung {
    /** KO-04: the shares of every class of [trait], or null when no individual of it is counted. */
    fun shares(counts: Map<KoerungCount, Int>, trait: KoerungTrait): List<KoerungShare>? {
        val classes = KoerungCount.of(trait)
        val counted = classes.sumOf { counts[it] ?: 0 }
        if (counted <= 0) return null
        return classes.map { KoerungShare(it, counted, roundedToOnePlace((counts[it] ?: 0) * 100.0 / counted)) }
    }

    /** KO-03: every limited class of every trait with counts, checked on the exact share. */
    fun checks(counts: Map<KoerungCount, Int>): List<KoerungCheck> = KoerungTrait.entries.flatMap { trait ->
        val shares = shares(counts, trait) ?: return@flatMap emptyList()
        shares.mapNotNull { share ->
            val limit = KoerungLimits.of(share.count) ?: return@mapNotNull null
            val count = counts[share.count] ?: 0
            // count / counted <= maxPercent / 100, compared without fractions.
            KoerungCheck(share.count, share.percent, limit.maxPercent, limit.source, within = count * 100L <= limit.maxPercent.toLong() * share.counted)
        }
    }

    /** KO-03: null without any checked trait, else whether every check is within the limits. */
    fun withinLimits(counts: Map<KoerungCount, Int>): Boolean? = checks(counts).takeIf { it.isNotEmpty() }?.all { it.within }

    private fun roundedToOnePlace(value: Double): Double = round(value * 10) / 10
}
