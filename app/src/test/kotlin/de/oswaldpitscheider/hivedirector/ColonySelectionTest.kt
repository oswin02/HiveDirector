package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR

/** Selecting in the colony list of the area "Colonies" (WA-19, LF-19), where the colonies stand at no apiary or at several. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp")
class ColonySelectionTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var colonies: ColonyRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.seed {
            colonies.create(ColonyInput(name = "Linde"))
            colonies.create(ColonyInput(name = "Akazie"))
        }
    }

    @Test
    fun `WA-19 and LF-19 a long press in the list of all colonies starts selecting, with the actions below the top bar`() {
        composeRule.waitForText("Linde")
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_selection_treat))).assertCountEquals(0)

        composeRule.onNode(hasText("Linde")).performTouchInput { longClick() }

        composeRule.waitForText(composeRule.activity.resources.getQuantityString(HivesR.plurals.hives_selected, 1, 1))
        listOf(HivesR.string.hives_selection_treat, HivesR.string.hives_selection_task, HivesR.string.hives_selection_template, HivesR.string.hives_migrate)
            .forEach { composeRule.onNode(hasText(text(it))).assertExists() }
    }

    @Test
    fun `WA-19 the menu of the list of all colonies selects all shown, and has nothing for one apiary`() {
        composeRule.waitForText("Linde")

        composeRule.onNode(hasContentDescription(text(UiR.string.core_ui_more_actions))).performClick()

        composeRule.onAllNodes(hasText(text(HivesR.string.hives_migrate))).assertCountEquals(0)
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_selection_scan))).assertCountEquals(0)
        composeRule.onNode(hasText(text(HivesR.string.hives_selection_all_shown))).performClick()

        composeRule.waitForText(composeRule.activity.resources.getQuantityString(HivesR.plurals.hives_selected, 2, 2))
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)
}
