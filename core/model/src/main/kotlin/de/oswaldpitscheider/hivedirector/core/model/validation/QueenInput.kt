package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [Queen] (QN-01, QN-03, QN-05 to QN-07). */
data class QueenInput(
    val studbookNumber: String? = null,
    val year: Int? = null,
    val marked: Boolean? = null,
    val clipped: Boolean? = null,
    val breed: QueenBreed? = null,
    val line: String? = null,
    val origin: QueenOrigin? = null,
    val status: QueenStatus = QueenStatus.ACTIVE,
    val statusDate: LocalDate? = null,
    val motherId: UUID? = null,
    val motherText: String? = null,
    val father: QueenFather? = null,
    val fatherQueenId: UUID? = null,
    val fatherText: String? = null,
    val mating: QueenMating? = null,
    val matingPlace: String? = null,
    val matingDate: LocalDate? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<Queen> = validate {
        val number = normalizeText(studbookNumber)
        val texts = listOf(line, motherText, fatherText, matingPlace).map(::normalizeText)
        val fatherQueen = fatherQueenId.takeIf { father == QueenFather.QUEEN || father == QueenFather.DRONE_COLONY }
        val date = matingDate.takeIf { mating != null }
        check(year != null || number != null, ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING) // QN-01
        check(year.isEmptyOrIn(Queen.FIRST_YEAR..today.year), ValidationError.QUEEN_YEAR_OUT_OF_RANGE) // HM-26
        check((number?.length ?: 0) <= Queen.NUMBER_MAX_LENGTH, ValidationError.QUEEN_NUMBER_TOO_LONG)
        check(texts.all { (it?.length ?: 0) <= Queen.TEXT_MAX_LENGTH }, ValidationError.QUEEN_TEXT_TOO_LONG)
        check(listOfNotNull(statusDate, date).none { it > today }, ValidationError.DATE_IN_FUTURE) // QN-03, QN-07
        check(motherId == null || normalizeText(motherText) == null, ValidationError.QUEEN_MOTHER_TWICE) // QN-05
        check(motherId != meta.id, ValidationError.QUEEN_MOTHER_CYCLE)
        check(fatherQueen == null || normalizeText(fatherText) == null, ValidationError.QUEEN_FATHER_TWICE) // QN-06
        thenBuild {
            Queen(
                meta = meta,
                studbookNumber = number,
                year = year,
                marked = marked,
                clipped = clipped,
                breed = breed,
                line = texts[0],
                origin = origin,
                status = status,
                statusDate = statusDate,
                motherId = motherId,
                motherText = texts[1],
                father = father,
                fatherQueenId = fatherQueen,
                fatherText = texts[2],
                mating = mating,
                matingPlace = texts[3].takeIf { mating == QueenMating.MATING_STATION },
                matingDate = date,
                notes = normalizeText(notes),
            )
        }
    }
}
