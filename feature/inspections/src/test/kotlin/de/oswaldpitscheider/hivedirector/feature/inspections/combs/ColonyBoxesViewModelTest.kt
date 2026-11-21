package de.oswaldpitscheider.hivedirector.feature.inspections.combs

import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.testing.FakeCombChangeRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.combChange
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ColonyBoxesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val changes = FakeCombChangeRepository()
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")

    @Test
    fun `CB-07 the honey supers and drone frames are the sums of the colony's records, and follow new records`() {
        changes.changes.value = listOf(
            combChange(linde, "2026-05-01", CombChanges(honeySupers = 2, droneFrames = 1)),
            combChange(linde, "2026-06-01", CombChanges(honeySupers = -1, foundation = 4)),
            combChange(akazie, "2026-06-01", CombChanges(honeySupers = 3)),
        )
        val boxes = ColonyBoxesViewModel(linde.meta.id, changes)

        assertEquals(CombChange.Boxes(honeySupers = 1, droneFrames = 1), boxes.state.value)

        changes.changes.value += combChange(linde, "2026-07-01", CombChanges(droneFrames = -1))
        assertEquals(CombChange.Boxes(honeySupers = 1, droneFrames = 0), boxes.state.value)
    }
}
