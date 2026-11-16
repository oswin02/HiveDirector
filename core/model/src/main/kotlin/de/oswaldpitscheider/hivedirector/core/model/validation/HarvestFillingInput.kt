package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [HarvestFilling] (HQ-07): whole numbers as typed. */
data class HarvestFillingInput(
    val batchId: UUID,
    val date: LocalDate,
    val jars: String = "",
    val labelFrom: String = "",
    val labelTo: String = "",
    val jarGrams: String = "",
    val notes: String? = null,
    /** ST-06: the stock items the filling used; each loses [jars] pieces. */
    val jarItemId: UUID? = null,
    val lidItemId: UUID? = null,
    val labelItemId: UUID? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<HarvestFilling> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        val jarCount = positiveWhole(jars)
        check(jarCount != null, ValidationError.JARS_INVALID)
        val from = labelFrom.trim()
        val to = labelTo.trim()
        check(from.isEmpty() == to.isEmpty(), ValidationError.LABEL_NUMBERS_INCOMPLETE)
        val fromNumber = positiveWhole(from)
        val toNumber = positiveWhole(to)
        if (from.isNotEmpty() && to.isNotEmpty()) {
            check(fromNumber != null && toNumber != null, ValidationError.LABEL_NUMBERS_INVALID)
            check(fromNumber == null || toNumber == null || fromNumber <= toNumber, ValidationError.LABEL_NUMBERS_ORDER)
        }
        val size = jarGrams.trim()
        val sizeNumber = positiveWhole(size)
        check(size.isEmpty() || sizeNumber != null, ValidationError.JAR_SIZE_INVALID)
        thenBuild {
            HarvestFilling(
                meta = meta,
                batchId = batchId,
                date = date,
                jars = jarCount!!,
                labelFrom = fromNumber,
                labelTo = toNumber,
                jarGrams = sizeNumber,
                notes = normalizeText(notes),
                jarItemId = jarItemId,
                lidItemId = lidItemId,
                labelItemId = labelItemId,
            )
        }
    }
}

/** A whole number of at least 1 with up to nine digits, or null. */
private fun positiveWhole(text: String): Int? = (parseWholeNumber(text) as? Validated.Valid)?.value?.takeIf { it >= 1 }
