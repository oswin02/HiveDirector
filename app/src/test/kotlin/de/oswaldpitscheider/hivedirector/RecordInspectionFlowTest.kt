package de.oswaldpitscheider.hivedirector

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR

/**
 * MVP flow "record an inspection" (screens and navigation), without scan until M7:
 * colony detail → inspect → fields → save → history shows the new entry.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class RecordInspectionFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var hives: HiveRepository

    @Inject
    lateinit var colonies: ColonyRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        runBlocking {
            val hive = (hives.create(HiveInput(number = "V-1")) as WriteResult.Saved<Hive>).value
            colonies.create(ColonyInput(name = "Linde"), Placing(hive.meta.id))
        }
    }

    @Test
    fun `IN-01 and IN-10 a recorded inspection shows in the colony's history`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()

        composeRule.waitForText(text(InspectionsR.string.inspections_add))
        composeRule.onNode(hasText(text(InspectionsR.string.inspections_history_empty))).assertExists()
        composeRule.onNode(hasText(text(InspectionsR.string.inspections_add))).performScrollTo().performClick()

        // Strength 4; the date stays today (IN-02).
        composeRule.waitForText(text(InspectionsR.string.inspections_strength))
        // Screen readers read the date field with its label and value, and can open the picker.
        val today = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(LocalDate.now())
        composeRule.onNode(
            hasContentDescription(text(InspectionsR.string.inspections_date), substring = true) and
                hasContentDescription(today, substring = true) and
                hasClickAction(),
        ).assertExists()
        // Strength comes before food stores, both offer 1 to 5.
        composeRule.onAllNodes(hasText("4") and hasClickAction()).onFirst().performClick()
        composeRule.onNode(hasText(text(UiR.string.core_ui_save))).performScrollTo().performClick()

        // Back on the colony detail, the history lists the new inspection with its strength.
        val summary = composeRule.activity.getString(InspectionsR.string.inspections_summary_strength, 4)
        composeRule.waitForText(summary)
        composeRule.onNode(hasText(text(InspectionsR.string.inspections_history_empty))).assertDoesNotExist()
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)
}

@OptIn(ExperimentalTestApi::class)
private fun AndroidComposeTestRule<*, out ComponentActivity>.waitForText(text: String) {
    // Room delivers on its own executor, which the Compose idling does not track.
    waitUntilAtLeastOneExists(hasText(text, substring = true), timeoutMillis = 5_000)
}
