package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.repository.HiveSetUp
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveSetup
import de.oswaldpitscheider.hivedirector.core.model.repository.Occupant
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import java.util.UUID

/** Writes through the fakes; a rejected placement restores both, like the real transaction (QR-27). */
class FakeHiveSetup(private val hives: FakeHiveRepository, private val colonies: FakeColonyRepository) : HiveSetup {
    override suspend fun create(input: HiveInput, id: UUID, occupant: Occupant): WriteResult<HiveSetUp> {
        val before = Triple(hives.hives.value, colonies.colonies.value, colonies.placements.value)
        val hive = when (val saved = hives.create(input, id)) {
            is WriteResult.Saved -> saved.value
            is WriteResult.Rejected -> return saved
            WriteResult.NotFound -> return WriteResult.NotFound
        }
        val placed = when (occupant) {
            Occupant.None -> null
            Occupant.NewColony -> colonies.create(ColonyInput(), Placing(id)).map { it.meta.id }
            is Occupant.Existing -> colonies.place(occupant.colonyId, Placing(id)).map { it.colonyId }
        }
        val failed: WriteResult<Nothing>? = when (placed) {
            null, is WriteResult.Saved -> null
            is WriteResult.Rejected -> placed
            WriteResult.NotFound -> WriteResult.NotFound
        }
        if (failed != null) {
            hives.hives.value = before.first
            colonies.colonies.value = before.second
            colonies.placements.value = before.third
            return failed
        }
        return WriteResult.Saved(HiveSetUp(hive, (placed as? WriteResult.Saved)?.value))
    }

    private fun <T, R> WriteResult<T>.map(block: (T) -> R): WriteResult<R> = when (this) {
        is WriteResult.Saved -> WriteResult.Saved(block(value))
        is WriteResult.Rejected -> this
        WriteResult.NotFound -> WriteResult.NotFound
    }
}
