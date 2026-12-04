package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.MatingNucs
import java.time.LocalDate
import java.util.UUID

/** RS-14: raw form values of one mating nuc: a hive or a free number, exactly one of them. */
data class RearingNucInput(
    val hiveId: UUID? = null,
    val label: String? = null,
    val givenDate: LocalDate? = null,
    val outcome: RearingOutcome = RearingOutcome.OPEN,
) {
    /**
     * A nuc of the series [seriesId] among its [others]. [previous] is the stored nuc of an edit: it keeps its hive or
     * number also when a second one arrived through sync, and the queen made from it.
     */
    fun toEntity(meta: RecordMeta, seriesId: UUID, today: LocalDate, others: List<RearingCell>, previous: RearingCell? = null): Validated<RearingCell> = validate {
        val number = normalizeText(label)
        check(hiveId != null || number != null, ValidationError.REARING_NUC_MISSING)
        check(hiveId == null || number == null, ValidationError.REARING_NUC_HIVE_AND_NUMBER)
        check((number?.length ?: 0) <= RearingCell.LABEL_MAX_LENGTH, ValidationError.REARING_NUC_NUMBER_TOO_LONG)
        check(givenDate == null || givenDate <= today, ValidationError.DATE_IN_FUTURE)
        val rest = others.filter { it.meta.id != previous?.meta?.id }
        check(hiveId == null || hiveId == previous?.hiveId || !MatingNucs.usesHive(rest, hiveId), ValidationError.REARING_NUC_HIVE_USED)
        check(number == null || MatingNucs.sameNumber(number, previous?.label) || !MatingNucs.usesNumber(rest, number), ValidationError.REARING_NUC_NUMBER_USED)
        thenBuild { RearingCell(meta, seriesId, hiveId, number, givenDate, outcome, previous?.queenId) }
    }
}

/** RS-14: several mating nucs added at once with the same day: the chosen hives and the typed numbers. */
data class RearingNucsInput(val hiveIds: List<UUID> = emptyList(), val labels: List<String> = emptyList(), val givenDate: LocalDate? = null) {
    /** The new nucs of the series [seriesId], hives first; all of them or the errors of all of them. */
    fun toEntities(newMeta: () -> RecordMeta, seriesId: UUID, today: LocalDate, others: List<RearingCell>): Validated<List<RearingCell>> {
        val inputs = hiveIds.map { RearingNucInput(hiveId = it, givenDate = givenDate) } +
            labels.filter { it.isNotBlank() }.map { RearingNucInput(label = it, givenDate = givenDate) }
        if (inputs.isEmpty()) return Validated.Invalid(setOf(ValidationError.REARING_NUC_MISSING))
        val made = mutableListOf<RearingCell>()
        val errors = linkedSetOf<ValidationError>()
        for (input in inputs) {
            when (val cell = input.toEntity(newMeta(), seriesId, today, others + made)) {
                is Validated.Valid -> made += cell.value
                is Validated.Invalid -> errors += cell.errors
            }
        }
        return if (errors.isEmpty()) Validated.Valid(made) else Validated.Invalid(errors)
    }

    companion object {
        private val SEPARATORS = Regex("[,;\\n]")

        /** The numbers typed into one field, separated by commas, semicolons or lines. */
        fun labelsOf(text: String): List<String> = text.split(SEPARATORS).map { it.trim() }.filter { it.isNotEmpty() }
    }
}
