package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveTypeSettingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory settings of the predefined hive types (HT-11), one per code. */
class FakeHiveTypeSettingRepository : HiveTypeSettingRepository {
    val settings = MutableStateFlow<List<HiveTypeSetting>>(emptyList())

    override fun observeAll(): Flow<List<HiveTypeSetting>> = settings

    override suspend fun save(input: HiveTypeSettingInput): WriteResult<HiveTypeSetting> {
        val existing = settings.value.find { it.code == input.code }
        val meta = existing?.meta?.copy(version = existing.meta.version + 1) ?: testMeta(HiveTypeSetting.idOf(input.code))
        return when (val result = input.toEntity(meta)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                settings.value = settings.value.filterNot { it.code == input.code } + result.value
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun reset(code: HiveType): WriteResult<Unit> {
        save(HiveTypeSettingInput(code))
        return WriteResult.Saved(Unit)
    }
}
