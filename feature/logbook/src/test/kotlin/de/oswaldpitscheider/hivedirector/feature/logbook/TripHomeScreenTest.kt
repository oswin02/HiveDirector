package de.oswaldpitscheider.hivedirector.feature.logbook

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

// VL-10: what the list shows for a trip from home.
@RunWith(AndroidJUnit4::class)
class TripHomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `VL-10 the list shows Home as start and destination`() {
        val trip = Trip(testMeta(), UUID.randomUUID(), UUID.randomUUID(), LocalDate.of(2026, 8, 1), 3, fromHome = true, toHome = true)

        composeRule.setContent { TripItem(TripRow(trip, "Pickup", null, from = null, to = null), showPerson = false, onClick = {}) }

        composeRule.onNodeWithText("Home → Home", substring = true).assertExists()
    }
}
