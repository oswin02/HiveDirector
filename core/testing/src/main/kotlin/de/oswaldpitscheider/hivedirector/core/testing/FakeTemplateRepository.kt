package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory templates with the rules of TP-01: unique names ignoring case, a fixed kind, the order by position. */
class FakeTemplateRepository : TemplateRepository {
    val templates = MutableStateFlow<List<Template>>(emptyList())

    override fun observeAll(): Flow<List<Template>> =
        templates.map { list -> list.sortedWith(compareBy<Template> { it.position }.thenBy(NaturalOrder) { it.name }) }

    override suspend fun find(id: UUID): Template? = templates.value.find { it.meta.id == id }

    override suspend fun create(input: TemplateInput): WriteResult<Template> =
        save(input, testMeta(), (templates.value.maxOfOrNull { it.position } ?: -1) + 1, null)

    override suspend fun update(id: UUID, input: TemplateInput): WriteResult<Template> {
        val existing = find(id) ?: return WriteResult.NotFound
        return save(input, existing.meta.copy(version = existing.meta.version + 1), existing.position, existing)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (find(id) == null) return WriteResult.NotFound
        templates.value = templates.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    override suspend fun reorder(ids: List<UUID>) {
        templates.value = templates.value.map { template ->
            val position = ids.indexOf(template.meta.id)
            if (position < 0 || position == template.position) template else template.copy(position = position)
        }
    }

    private fun save(input: TemplateInput, meta: RecordMeta, position: Int, existing: Template?): WriteResult<Template> =
        when (val result = input.toEntity(meta, position)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                val errors = buildSet {
                    if (templates.value.any { it.meta.id != meta.id && it.name.equals(result.value.name, ignoreCase = true) }) {
                        add(ValidationError.TEMPLATE_NAME_TAKEN)
                    }
                    if (existing != null && existing.kind != result.value.kind) add(ValidationError.TEMPLATE_KIND_CHANGED)
                }
                if (errors.isNotEmpty()) {
                    WriteResult.Rejected(errors)
                } else {
                    templates.value = templates.value.filterNot { it.meta.id == meta.id } + result.value
                    WriteResult.Saved(result.value)
                }
            }
        }
}

/** A template at [position]; a treatment with withdrawal days unless another [content] is given. */
fun template(
    name: String,
    content: TemplateContent = TemplateContent.Treatment("Oxalic acid", withdrawalDays = 0),
    position: Int = 0,
    quickAction: Boolean = false,
): Template = Template(testMeta(), name, position, quickAction, content)
