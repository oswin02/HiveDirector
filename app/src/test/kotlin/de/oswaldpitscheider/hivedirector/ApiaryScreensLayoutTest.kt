package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR

/**
 * Where the buttons of the apiary screens stand (LF-12, LF-17, LF-18): the "+" in the top bar, the actions of an
 * apiary in the menu of its top bar, the position symbols at the coordinate fields. Small tests of what a screen
 * shows, which a ViewModel cannot tell.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ApiaryScreensLayoutTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var apiaries: ApiaryRepository

    @Inject
    lateinit var tasks: TaskRepository

    private lateinit var waldrand: UUID

    @Before
    fun setUp() {
        hiltRule.inject()
        waldrand = composeRule.seed {
            apiaries.create(ApiaryInput(name = "Obstwiese", latitude = 46.5, longitude = 11.3))
            (apiaries.create(ApiaryInput(name = "Waldrand")) as WriteResult.Saved).value.meta.id
        }
    }

    @Test
    fun `LF-12 the plus for a new apiary stands in the top bar, not as a floating button`() {
        openApiaries()
        val add = composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_apiary_add)))

        assertTrue("the plus is at the top of the screen", add.getUnclippedBoundsInRoot().top < TOP_BAR_HEIGHT)
    }

    @Test
    fun `LF-17 the colony list of an apiary holds no row of buttons, its actions are in the menu`() {
        openApiaries()
        composeRule.waitForText("Obstwiese")
        composeRule.onNode(hasText("Obstwiese")).performClick()

        // Only the symbols for navigating (the apiary has coordinates) and the plus stand in the top bar.
        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_navigate)))
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_migrate))).assertCountEquals(0)
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_selection_all))).assertCountEquals(0)

        composeRule.onNode(hasContentDescription(text(UiR.string.core_ui_more_actions))).performClick()

        listOf(
            HivesR.string.hives_apiary_edit, HivesR.string.hives_migrate, HivesR.string.hives_selection_all,
            HivesR.string.hives_selection_scan, HivesR.string.hives_scan_with_template,
        ).forEach { composeRule.onNode(hasText(text(it))).assertExists() }
    }

    @Test
    fun `LF-17 an apiary without coordinates offers no navigation`() {
        openApiaries()
        composeRule.waitForText("Waldrand")
        composeRule.onNode(hasText("Waldrand")).performClick()

        composeRule.waitFor(hasContentDescription(text(UiR.string.core_ui_more_actions)))
        composeRule.onAllNodes(hasContentDescription(text(HivesR.string.hives_navigate))).assertCountEquals(0)
    }

    @Test
    fun `WA-21 WA-22 the colony list of an apiary shows its open tasks and adds one with the apiary chosen`() {
        composeRule.seed { tasks.create(TaskInput(apiaryId = waldrand, dueDate = LocalDate.of(2030, 1, 1), title = "Zaun richten")) }
        openApiaries()
        composeRule.waitForText("Waldrand")
        composeRule.onNode(hasText("Waldrand")).performClick()

        composeRule.waitForText("Zaun richten")
        composeRule.onNode(hasContentDescription(text(UiR.string.core_ui_more_actions))).performClick()
        composeRule.onNode(hasText(text(HivesR.string.hives_apiary_add_task))).performClick()

        composeRule.waitForText(text(RemindersR.string.reminders_task_new))
        composeRule.onNode(hasText("Waldrand")).assertExists()
    }

    @Test
    fun `LF-18 the apiary form takes the position with symbols in the top bar, not with buttons or at the fields`() {
        openApiaries()
        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_apiary_add))).performClick()

        val take = composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_apiary_use_position)))
        val paste = composeRule.onNode(hasContentDescription(text(HivesR.string.hives_apiary_paste)))

        assertTrue("take is in the top bar", take.getUnclippedBoundsInRoot().top < TOP_BAR_HEIGHT)
        assertTrue("paste is in the top bar", paste.getUnclippedBoundsInRoot().top < TOP_BAR_HEIGHT)
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_apiary_use_position))).assertCountEquals(0)
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_apiary_paste))).assertCountEquals(0)
    }

    private fun openApiaries() {
        composeRule.waitFor(hasText(text(R.string.app_nav_apiaries)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).performClick()
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    private companion object {
        val TOP_BAR_HEIGHT = 120.dp
    }
}
