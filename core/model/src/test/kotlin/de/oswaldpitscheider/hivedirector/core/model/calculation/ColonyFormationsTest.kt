package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// CF-03: the origin of the new colony follows the kind.
class ColonyFormationsTest {

    @Test
    fun `CF-03 the four splits give the origin SPLIT, a swarm caught SWARM, a purchase and a package their own`() {
        listOf(FormationKind.BROOD_SPLIT, FormationKind.FLYING_SPLIT, FormationKind.ARTIFICIAL_SWARM, FormationKind.SHAKEN_SWARM)
            .forEach { assertEquals(ColonyOrigin.SPLIT, ColonyFormations.originOf(it), it.name) }
        assertEquals(ColonyOrigin.SWARM, ColonyFormations.originOf(FormationKind.SWARM_CAUGHT))
        assertEquals(ColonyOrigin.PURCHASED, ColonyFormations.originOf(FormationKind.PURCHASED))
        assertEquals(ColonyOrigin.PACKAGE, ColonyFormations.originOf(FormationKind.PACKAGE))
    }

    @Test
    fun `CF-03 a merge forms no colony and gives no origin`() {
        assertNull(ColonyFormations.originOf(FormationKind.MERGE))
    }

    @Test
    fun `CF-03 CF-04 the four splits are the kinds with combs and a mother colony`() {
        assertEquals(
            setOf(FormationKind.BROOD_SPLIT, FormationKind.FLYING_SPLIT, FormationKind.ARTIFICIAL_SWARM, FormationKind.SHAKEN_SWARM),
            FormationKind.entries.filter { it.isSplit }.toSet(),
        )
    }
}
