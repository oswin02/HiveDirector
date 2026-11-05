package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The templates of the operation (TP-01 to TP-04). */
interface TemplateRepository {
    /** Live templates by position; equal positions in natural order of their names (TP-01, TP-10). */
    fun observeAll(): Flow<List<Template>>

    suspend fun find(id: UUID): Template?

    /** Adds the template at the end of the list. Rejects a name another live template has, ignoring case (TP-01). */
    suspend fun create(input: TemplateInput): WriteResult<Template>

    /** Rejects another kind (TP-01) and a name another live template has. */
    suspend fun update(id: UUID, input: TemplateInput): WriteResult<Template>

    suspend fun delete(id: UUID): WriteResult<Unit>

    /** TP-01: gives the templates the positions of [ids]; only templates whose position changes are written. */
    suspend fun reorder(ids: List<UUID>)
}
