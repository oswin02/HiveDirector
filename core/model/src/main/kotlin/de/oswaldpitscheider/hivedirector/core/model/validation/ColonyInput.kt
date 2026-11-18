package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate

private val INSPECTION_INTERVAL_DAYS = 1..60

/** Raw form values of a [Colony]. */
data class ColonyInput(
    val name: String? = null,
    val origin: ColonyOrigin? = null,
    val originNotes: String? = null,
    val status: ColonyStatus = ColonyStatus.ACTIVE,
    val inspectionIntervalDays: Int? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<Colony> = validate {
        check(inspectionIntervalDays.isEmptyOrIn(INSPECTION_INTERVAL_DAYS), ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE) // HM-22
        thenBuild {
            Colony(
                meta = meta,
                name = normalizeText(name),
                origin = origin,
                originNotes = normalizeText(originNotes),
                status = status,
                inspectionIntervalDays = inspectionIntervalDays,
                notes = normalizeText(notes),
            )
        }
    }
}
