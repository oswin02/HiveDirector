package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR

/** LF-15: on the colony page the main action is the only filled button, the others are outlined. */
@HiltAndroidTest
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp")
class ButtonEmphasisTest {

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
        composeRule.seed {
            val hive = (hives.create(HiveInput(number = "V-1")) as WriteResult.Saved<Hive>).value
            (colonies.create(ColonyInput(name = "Linde"), Placing(hive.meta.id, LocalDate.now().minusYears(1))) as WriteResult.Saved<Colony>).value
        }
    }

    @Test
    fun `LF-15 on the colony page record inspection is filled, treatment, task and move are outlined`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()

        // HM-44, HM-41: the actions are at the top, "Move" at the end; each colour is read while its button is in view.
        val filled = button(InspectionsR.string.inspections_add).insidePixel()
        val outlined = listOf(
            RemindersR.string.reminders_colony_action_treatment,
            RemindersR.string.reminders_colony_action_task,
            HivesR.string.hives_move,
        ).map { button(it).insidePixel() }

        assertNotEquals("record inspection is filled", outlined.first(), filled)
        assertEquals("treatment, task and move look the same, outlined", 1, outlined.distinct().size)
    }

    /** The button with this text, scrolled into view; the text is a child of the clickable button. */
    private fun button(resId: Int): SemanticsNodeInteraction {
        val text = composeRule.activity.getString(resId)
        return composeRule.waitFor(hasText(text) and hasClickAction()).also { it.performScrollTo() }
    }

    /** The colour inside the button next to its left edge, where there is no text. */
    private fun SemanticsNodeInteraction.insidePixel(): Color {
        val image = captureToImage().toPixelMap()
        return image[image.width / 20, image.height / 2]
    }
}
