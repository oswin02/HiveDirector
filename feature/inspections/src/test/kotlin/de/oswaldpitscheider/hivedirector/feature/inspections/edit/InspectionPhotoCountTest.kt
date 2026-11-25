package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import de.oswaldpitscheider.hivedirector.feature.inspections.history.toRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

// PH-01 to PH-03, AT-07, AT-08: the photos block of the inspection form.
// PH-05: the history row of an inspection says how many photos it has.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class InspectionPhotoCountTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `PH-05 the history row of an inspection with photos says how many it has`() {
        val inspection = de.oswaldpitscheider.hivedirector.core.testing.inspection(
            de.oswaldpitscheider.hivedirector.core.testing.colony("Linde"), "2026-06-01", strength = 4,
        )
        composeRule.setContent {
            MaterialTheme { de.oswaldpitscheider.hivedirector.feature.inspections.history.InspectionHistoryRowContent(inspection.toRow(personName = null, apiaryName = null, photoCount = 3), onOpen = {}) }
        }

        composeRule.onNodeWithText("Strength 4 · 3 photos").assertIsDisplayed()
    }

    @Test
    fun `PH-05 the history row of an inspection without photos says nothing about photos`() {
        val inspection = de.oswaldpitscheider.hivedirector.core.testing.inspection(de.oswaldpitscheider.hivedirector.core.testing.colony("Linde"), "2026-06-01", strength = 4)
        composeRule.setContent {
            MaterialTheme { de.oswaldpitscheider.hivedirector.feature.inspections.history.InspectionHistoryRowContent(inspection.toRow(personName = null, apiaryName = null, photoCount = 0), onOpen = {}) }
        }

        composeRule.onNodeWithText("Strength 4").assertIsDisplayed()
    }
}
