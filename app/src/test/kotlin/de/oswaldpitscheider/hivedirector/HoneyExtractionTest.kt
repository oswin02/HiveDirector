package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestRemovalInput
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.harvest.R as HarvestR

/** HV-15, HV-21, HV-22: the removals wait in "Not extracted yet" and go into a batch with an extraction. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp")
class HoneyExtractionTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var colonies: ColonyRepository

    @Inject
    lateinit var removals: HarvestRemovalRepository

    @Inject
    lateinit var harvest: HarvestRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.seed {
            val linde = (colonies.create(ColonyInput(name = "Linde")) as WriteResult.Saved<Colony>).value
            removals.create(HarvestRemovalInput(linde.meta.id, LocalDate.now(), "5"), Grams(2_000))
            harvest.createBatch(HarvestBatchInput("2026-07-A", LocalDate.now()))
        }
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    private fun openHarvest() {
        composeRule.waitFor(hasText(text(R.string.app_nav_more)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
        composeRule.waitFor(hasText(text(R.string.app_more_harvest))).performClick()
    }

    @Test
    fun `HV-15 HV-21 the honey harvest overview says how many removals wait, and lists them`() {
        openHarvest()
        composeRule.waitForText("1 removal waits for an extraction")

        composeRule.onNode(hasText(text(HarvestR.string.harvest_not_extracted))).performClick()

        composeRule.waitForText("Linde")
        composeRule.waitForText("5 combs")
    }

    @Test
    fun `HV-22 an extraction takes the removal, presets the amount with the estimate and shows in the batch`() {
        openHarvest()
        composeRule.waitForText("2026-07-A")
        composeRule.onNode(hasText("2026-07-A")).performClick()
        composeRule.waitFor(hasText(text(HarvestR.string.harvest_extraction_record))).performScrollTo().performClick()

        composeRule.waitForText(text(HarvestR.string.harvest_extraction_removals))
        composeRule.onNode(hasText("Linde")).performClick()
        composeRule.waitForText("Estimate of the chosen removals: about 10 kg")
        composeRule.onNode(hasText(text(UiR.string.core_ui_save))).performScrollTo().performClick()

        composeRule.waitForText("Estimate of the removals: about 10 kg")
    }
}
