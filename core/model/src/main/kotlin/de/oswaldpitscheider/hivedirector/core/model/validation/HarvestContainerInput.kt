package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.util.UUID

/** Raw form values of a [HarvestContainer] (HV-26, HV-29). Uniqueness of the name is checked by the repository. */
data class HarvestContainerInput(val name: String? = null, val typeId: UUID? = null) {
    fun toEntity(meta: RecordMeta): Validated<HarvestContainer> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@HarvestContainerInput.name)?.length ?: 0) <= HarvestContainer.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        thenBuild { HarvestContainer(meta, name.value, typeId) }
    }
}
