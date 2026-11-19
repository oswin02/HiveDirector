package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.FormationKind

object ColonyFormations {
    /** CF-03: the origin of the colony a formation makes; a merge makes none. */
    fun originOf(kind: FormationKind): ColonyOrigin? = when (kind) {
        FormationKind.BROOD_SPLIT, FormationKind.FLYING_SPLIT, FormationKind.ARTIFICIAL_SWARM, FormationKind.SHAKEN_SWARM -> ColonyOrigin.SPLIT
        FormationKind.SWARM_CAUGHT -> ColonyOrigin.SWARM
        FormationKind.PURCHASED -> ColonyOrigin.PURCHASED
        FormationKind.PACKAGE -> ColonyOrigin.PACKAGE
        FormationKind.MERGE -> null
    }
}
