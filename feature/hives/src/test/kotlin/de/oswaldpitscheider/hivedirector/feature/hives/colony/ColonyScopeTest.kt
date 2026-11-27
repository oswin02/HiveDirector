package de.oswaldpitscheider.hivedirector.feature.hives.colony

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

class ColonyScopeTest {

    private val apiary = UUID.randomUUID()

    @Test
    fun `HM-46 the scope takes the filter active or all and the apiary as the list had them`() {
        assertEquals(ColonyScope(apiary, includeInactive = false), ColonyScope.of(ColonyFilter.ACTIVE, apiary))
        assertEquals(ColonyScope(null, includeInactive = true), ColonyScope.of(ColonyFilter.ALL, null))
    }

    @Test
    fun `HM-46 the colonies still open today are swiped as the active colonies`() {
        assertEquals(ColonyScope(apiary, includeInactive = false), ColonyScope.of(ColonyFilter.OPEN_TODAY, apiary))
    }
}
