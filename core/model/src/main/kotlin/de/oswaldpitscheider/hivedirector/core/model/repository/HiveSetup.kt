package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import java.util.UUID

/** QR-25, QR-27: what lives in a hive created at the first scan of its label (ADR 0040). */
sealed interface Occupant {
    /** A colony without name or other fields. */
    data object NewColony : Occupant

    /** An active colony without a hive. */
    data class Existing(val colonyId: UUID) : Occupant

    data object None : Occupant
}

/** The hive saved by [HiveSetup.create] and the colony living in it, if any. */
data class HiveSetUp(val hive: Hive, val colonyId: UUID?)

/** Sets up a hive together with its colony (QR-27). */
interface HiveSetup {
    /**
     * Saves the hive with the UUID [id] of its label and, with an [occupant], places that colony in it from today.
     * Either everything is saved or nothing; the rules of the hive and of the placement apply (HM-12, HM-31, HM-37).
     */
    suspend fun create(input: HiveInput, id: UUID, occupant: Occupant): WriteResult<HiveSetUp>
}
