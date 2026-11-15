package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

private const val MAX_AGENT = 60

/** Raw form values of a [HarvestCleaning] (HQ-13). */
data class HarvestCleaningInput(
    val date: LocalDate,
    val cleaned: Set<CleaningItem> = emptySet(),
    val checked: Set<CleaningCheck> = emptySet(),
    val agent: String? = null,
    val personId: UUID? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<HarvestCleaning> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check(cleaned.isNotEmpty() || checked.isNotEmpty(), ValidationError.CLEANING_EMPTY)
        val agentText = normalizeText(agent)
        check(cleaned.isEmpty() || (agentText != null && agentText.length <= MAX_AGENT), ValidationError.AGENT_INVALID)
        check(agentText == null || agentText.length <= MAX_AGENT, ValidationError.AGENT_INVALID)
        thenBuild { HarvestCleaning(meta, date, cleaned, checked, agentText, personId, normalizeText(notes)) }
    }
}
