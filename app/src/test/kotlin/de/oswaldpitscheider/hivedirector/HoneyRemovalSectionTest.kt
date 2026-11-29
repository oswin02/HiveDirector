package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveTypeSettingInput
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.harvest.R as HarvestR
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR
import de.oswaldpitscheider.hivedirector.feature.scanner.R as ScannerR
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR

/** HV-12, HV-18, LF-15: the colony page has the outlined button "Record removal", except for a hive type without removal. */
@HiltAndroidTest
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp")
class HoneyRemovalSectionTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var hives: HiveRepository

    @Inject
    lateinit var colonies: ColonyRepository

    @Inject
    lateinit var typeSettings: HiveTypeSettingRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.seed {
            typeSettings.save(HiveTypeSettingInput(HiveType.DADANT, combWeightKg = "2"))
            val dadant = (hives.create(HiveInput(number = "V-1", type = HiveType.DADANT)) as WriteResult.Saved<Hive>).value
            val nuc = (hives.create(HiveInput(number = "N-1", type = HiveType.NUCLEUS_BOX)) as WriteResult.Saved<Hive>).value
            colonies.create(ColonyInput(name = "Linde"), Placing(dadant.meta.id, LocalDate.now().minusYears(1)))
            colonies.create(ColonyInput(name = "Mini"), Placing(nuc.meta.id, LocalDate.now().minusYears(1)))
        }
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    @Test
    fun `HV-12 LF-15 the colony page has the button record removal, outlined like the treatment`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()

        val removal = button(HarvestR.string.harvest_colony_action_removal)
        val treatment = button(RemindersR.string.reminders_colony_action_treatment)

        assertNotEquals("filled", removal.insidePixel(), Color.Unspecified)
        org.junit.Assert.assertEquals(treatment.insidePixel(), removal.insidePixel())
    }

    @Test
    fun `HV-18 a colony in a nucleus box has no button record removal`() {
        composeRule.waitForText("Mini")
        composeRule.onNode(hasText("Mini")).performClick()
        composeRule.waitForText(text(InspectionsR.string.inspections_add))

        composeRule.onAllNodes(hasText(text(HarvestR.string.harvest_colony_action_removal))).assertCountEquals(0)
    }

    @Test
    fun `HV-16 the removal form says that only full combs of the honey chamber count, and nothing about the brood chamber`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()
        button(HarvestR.string.harvest_colony_action_removal).performClick()

        composeRule.waitForText(text(HarvestR.string.harvest_removal_combs_hint))
        composeRule.onAllNodes(hasText("brood", substring = true, ignoreCase = true)).assertCountEquals(0)
    }

    @Test
    fun `HV-14 scan removals is in the menu of the colony list and a symbol of the honey harvest overview`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasContentDescription(text(UiR.string.core_ui_more_actions))).performClick()
        composeRule.waitForText(text(HivesR.string.hives_scan_removals))

        composeRule.onNode(hasText(text(HivesR.string.hives_scan_removals))).performClick()
        composeRule.waitForText(text(ScannerR.string.scanner_removal_title))
    }

    @Test
    fun `HV-14 the honey harvest overview has the symbol to scan removals`() {
        composeRule.waitFor(hasText(text(R.string.app_nav_more)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
        composeRule.waitFor(hasText(text(R.string.app_more_harvest))).performClick()

        composeRule.waitFor(hasContentDescription(text(HarvestR.string.harvest_scan_removals)))
    }

    @Test
    fun `HV-13 HV-17 plus and minus change the combs by one, and the estimate follows`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()
        button(HarvestR.string.harvest_colony_action_removal).performClick()
        composeRule.waitForText(text(HarvestR.string.harvest_removal_combs))

        repeat(3) { composeRule.onNode(hasContentDescription(text(UiR.string.core_ui_more))).performClick() }
        composeRule.waitForText("Estimate: about 6 kg")

        composeRule.onNode(hasContentDescription(text(UiR.string.core_ui_fewer))).performClick()
        composeRule.waitForText("Estimate: about 4 kg")
    }

    private fun button(resId: Int): SemanticsNodeInteraction =
        composeRule.waitFor(hasText(text(resId)) and hasClickAction()).also { it.performScrollTo() }

    private fun SemanticsNodeInteraction.insidePixel(): Color {
        val image = captureToImage().toPixelMap()
        return image[image.width / 20, image.height / 2]
    }
}
