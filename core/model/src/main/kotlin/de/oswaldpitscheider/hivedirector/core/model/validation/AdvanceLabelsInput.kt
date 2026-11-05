package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HiveNumber

/** Numbers of the labels printed in advance, and the numbers left out because a live hive has them (QR-19). */
data class AdvanceLabels(val numbers: List<HiveNumber>, val skipped: List<HiveNumber>)

/**
 * A prefix and a range of numbers for labels printed in advance (QR-19, ADR 0024), e.g. `V-` from 1 to 24
 * gives `V-001` to `V-024`. Nothing is stored; the hives are created when their labels are scanned (QR-25).
 */
data class AdvanceLabelsInput(val prefix: String, val from: Int?, val to: Int?) {

    /** [existing] are the numbers of the live hives; they are skipped, ignoring case. */
    fun toLabels(existing: Set<String>): Validated<AdvanceLabels> {
        if (from == null || to == null || from < 0 || from > to) return Validated.Invalid(setOf(ValidationError.LABEL_RANGE_INVALID))
        if (to - from + 1 > MAX_LABELS) return Validated.Invalid(setOf(ValidationError.LABEL_RANGE_TOO_LARGE))
        val texts = (from..to).map { prefix.trim() + it.toString().padStart(MIN_DIGITS, '0') }
        if (texts.any { HiveNumber.FORBIDDEN_CHAR in it }) return Validated.Invalid(setOf(ValidationError.HIVE_NUMBER_CONTAINS_PIPE))
        if (texts.any { it.length > HiveNumber.ENTERED_MAX_LENGTH }) return Validated.Invalid(setOf(ValidationError.HIVE_NUMBER_TOO_LONG))
        val taken = existing.map { it.lowercase() }.toSet()
        val (skipped, free) = texts.map(::HiveNumber).partition { it.value.lowercase() in taken }
        return Validated.Valid(AdvanceLabels(numbers = free, skipped = skipped))
    }

    companion object {
        const val MIN_DIGITS = 3
        const val MAX_LABELS = 200
    }
}
