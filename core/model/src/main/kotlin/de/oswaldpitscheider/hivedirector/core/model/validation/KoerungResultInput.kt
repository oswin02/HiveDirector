package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.KoerungSample
import de.oswaldpitscheider.hivedirector.core.model.KoerungTrait
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [KoerungResult] (KO-01, KO-02); the means in hundredths. */
data class KoerungResultInput(
    val queenId: UUID,
    val date: LocalDate,
    val kind: KoerungKind,
    val wingsQueen: Int? = null,
    val workers: Int? = null,
    val drones: Int? = null,
    val cubitalIndexHundredths: Int? = null,
    val hantelIndexHundredths: Int? = null,
    val discoidalShiftHundredths: Int? = null,
    val counts: Map<KoerungCount, Int> = emptyMap(),
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<KoerungResult> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check(listOf(wingsQueen, workers, drones).all { it == null || it >= 1 }, ValidationError.KOERUNG_SAMPLE_INVALID)
        check(
            listOf(cubitalIndexHundredths, hantelIndexHundredths).all { it == null || it >= 0 } &&
                discoidalShiftHundredths.let { it == null || it in -KoerungResult.DISCOIDAL_SHIFT_LIMIT..KoerungResult.DISCOIDAL_SHIFT_LIMIT },
            ValidationError.KOERUNG_MEAN_OUT_OF_RANGE,
        )
        check(counts.values.all { it >= 0 }, ValidationError.KOERUNG_COUNT_NEGATIVE)
        check(
            KoerungTrait.entries.all { trait ->
                val sample = when (trait.sample) {
                    KoerungSample.WORKERS -> workers
                    KoerungSample.DRONES -> drones
                }
                sample == null || KoerungCount.of(trait).sumOf { counts[it]?.coerceAtLeast(0) ?: 0 } <= sample
            },
            ValidationError.KOERUNG_COUNTS_EXCEED_SAMPLE,
        )
        thenBuild {
            KoerungResult(
                meta, queenId, date, kind, wingsQueen, workers, drones, cubitalIndexHundredths, hantelIndexHundredths, discoidalShiftHundredths,
                counts.filterValues { it > 0 },
            )
        }
    }
}
