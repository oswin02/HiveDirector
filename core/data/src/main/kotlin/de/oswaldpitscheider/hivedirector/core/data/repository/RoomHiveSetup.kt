package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveSetUp
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveSetup
import de.oswaldpitscheider.hivedirector.core.model.repository.Occupant
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import java.util.UUID
import javax.inject.Inject

/** QR-27: the writes of both repositories run in one transaction; a rejected placement undoes the hive. */
class RoomHiveSetup @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val hives: RoomHiveRepository,
    private val colonies: RoomColonyRepository,
) : HiveSetup {

    /** Leaves the transaction so that it is rolled back, carrying the result to report. */
    private class RolledBack(val result: WriteResult<Nothing>) : Exception()

    override suspend fun create(input: HiveInput, id: UUID, occupant: Occupant): WriteResult<HiveSetUp> = try {
        db.withTransaction {
            val hive = when (val saved = hives.create(input, id)) {
                is WriteResult.Saved -> saved.value
                is WriteResult.Rejected -> return@withTransaction saved
                WriteResult.NotFound -> return@withTransaction WriteResult.NotFound
            }
            val placing = Placing(id)
            val colonyId = when (occupant) {
                Occupant.None -> null
                Occupant.NewColony -> colonies.create(ColonyInput(), placing).orRollBack().meta.id
                is Occupant.Existing -> colonies.place(occupant.colonyId, placing).orRollBack().colonyId
            }
            WriteResult.Saved(HiveSetUp(hive, colonyId))
        }
    } catch (e: RolledBack) {
        e.result
    }

    private fun <T> WriteResult<T>.orRollBack(): T = when (this) {
        is WriteResult.Saved -> value
        is WriteResult.Rejected -> throw RolledBack(this)
        WriteResult.NotFound -> throw RolledBack(WriteResult.NotFound)
    }
}
