package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveTypeSettingInput
import kotlinx.coroutines.flow.Flow

/** The changes of the predefined hive types (HT-11, ADR 0056). */
interface HiveTypeSettingRepository {
    /** The settings that exist; a type without one has its defaults. */
    fun observeAll(): Flow<List<HiveTypeSetting>>

    /** Saves the setting of [HiveTypeSettingInput.code]: its first change makes the record, later ones change it. */
    suspend fun save(input: HiveTypeSettingInput): WriteResult<HiveTypeSetting>

    /** Returns the type to its defaults (HT-11). */
    suspend fun reset(code: HiveType): WriteResult<Unit>
}
