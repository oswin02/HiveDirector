package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** BT-06: the yearly breeding assessment of a colony. The colony is the parent; the id comes from colony and year, so devices merge it. */
data class BreedingAssessment(
    override val meta: RecordMeta,
    val colonyId: UUID,
    /** The year of the in-wintering. */
    val year: Int,
    val springDevelopment: TraitScore? = null,
    /** Colony strength at the start of the early flow. */
    val earlyFlowStrength: TraitScore? = null,
    /** Occupied bee streets (Wabengassen) at the in-wintering. */
    val winteringIn: Int? = null,
    /** Occupied bee streets at the out-wintering in the spring after [year]. */
    val winteringOut: Int? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId

    companion object {
        const val FIRST_YEAR = 2000
        val STREETS = 0..30
    }
}
