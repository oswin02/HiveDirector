package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomTemplateRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : TemplateRepository {
    private val templates = db.templateDao()

    override fun observeAll(): Flow<List<Template>> =
        templates.observeLive().map { rows -> rows.map { it.toDomain() }.sortedWith(ORDER) }

    override suspend fun find(id: UUID): Template? = templates.findLive(id)?.toDomain()

    override suspend fun create(input: TemplateInput): WriteResult<Template> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val position = (templates.findAllLive().maxOfOrNull { it.position } ?: -1) + 1
            save(input, stamp.newMeta(ids), position, kind = null) { templates.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: TemplateInput): WriteResult<Template> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = templates.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val old = row.toDomain()
            save(input, stamp.touch(old.meta), old.position, old.kind) { templates.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = templates.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val template = row.toDomain()
            templates.update(template.copy(meta = stamp.delete(template.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    override suspend fun reorder(ids: List<UUID>) {
        val stamp = stamp(clock, devices)
        db.withTransaction {
            val rows = templates.findAllLive().associateBy { it.meta.id }
            ids.forEachIndexed { position, id ->
                val row = rows[id] ?: return@forEachIndexed
                if (row.position == position) return@forEachIndexed
                val template = row.toDomain()
                templates.update(template.copy(meta = stamp.touch(template.meta), position = position).toEntity(row.meta.syncedVersion))
            }
        }
    }

    /**
     * Validates [input] together with the unique name and the fixed [kind] (TP-01); [kind] is null for a new template.
     * Runs inside the caller's transaction.
     */
    private suspend fun save(
        input: TemplateInput,
        meta: RecordMeta,
        position: Int,
        kind: TemplateKind?,
        write: suspend (Template) -> Unit,
    ): WriteResult<Template> {
        val validated = input.toEntity(meta, position)
        val template = (validated as? Validated.Valid)?.value
        // Compared in Kotlin, because SQLite ignores case for ASCII letters only.
        val taken = template != null &&
            templates.findAllLive().any { it.meta.id != meta.id && it.name.equals(template.name, ignoreCase = true) }
        return validated.withRules {
            if (taken) add(ValidationError.TEMPLATE_NAME_TAKEN)
            if (kind != null && template != null && template.kind != kind) add(ValidationError.TEMPLATE_KIND_CHANGED)
        }.saveWith { write(it) }
    }

    private companion object {
        val ORDER: Comparator<Template> = compareBy<Template> { it.position }.thenBy(NaturalOrder) { it.name }
    }
}
