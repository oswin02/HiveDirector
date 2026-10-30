package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate

private val INSPECTION_INTERVAL_DAYS = 1..60
private const val FIRST_QUEEN_YEAR = 2000

/** Raw form values of a [Colony]. */
data class ColonyInput(
    val name: String? = null,
    val origin: ColonyOrigin? = null,
    val originNotes: String? = null,
    val queenYear: Int? = null,
    val queenMarked: Boolean? = null,
    val queenNotes: String? = null,
    val status: ColonyStatus = ColonyStatus.ACTIVE,
    val inspectionIntervalDays: Int? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<Colony> = validate {
        val name = normalizeText(name)
        check(name != null, ValidationError.NAME_MISSING)
        check(inspectionIntervalDays.isEmptyOrIn(INSPECTION_INTERVAL_DAYS), ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE) // HM-22
        check(queenYear.isEmptyOrIn(FIRST_QUEEN_YEAR..today.year), ValidationError.QUEEN_YEAR_OUT_OF_RANGE) // HM-26
        thenBuild {
            Colony(
                meta = meta,
                name = name!!,
                origin = origin,
                originNotes = normalizeText(originNotes),
                queenYear = queenYear,
                queenMarked = queenMarked,
                queenNotes = normalizeText(queenNotes),
                status = status,
                inspectionIntervalDays = inspectionIntervalDays,
                notes = normalizeText(notes),
            )
        }
    }
}
