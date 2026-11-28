package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MapDiagnosticsTest {
    @Test
    fun `AM-10 the error log names the map and the opening without the area`() {
        assertEquals("Map", ErrorArea.MAP.label)
        assertEquals("Map opened", Steps.MAP_OPENED)
    }
}
