package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR

/** WA-05, WA-06 through the real screens: the round form and the round together (#102). */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class RoundFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var apiaries: ApiaryRepository

    @Inject
    lateinit var hives: HiveRepository

    @Inject
    lateinit var colonies: ColonyRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.seed {
            // Two apiaries, so the area starts with the apiary overview.
            val orchard = (apiaries.create(ApiaryInput(name = "Obstwiese")) as WriteResult.Saved<Apiary>).value
            apiaries.create(ApiaryInput(name = "Waldrand"))
            listOf("V-1" to "Linde", "V-2" to "Akazie").forEach { (number, name) ->
                val hive = (hives.create(HiveInput(number = number, apiaryId = orchard.meta.id)) as WriteResult.Saved<Hive>).value
                colonies.create(ColonyInput(name = name), Placing(hive.meta.id))
            }
        }
    }

    private fun text(resId: Int, vararg args: Any) = composeRule.activity.getString(resId, *args)

    @Test
    fun `WA-05 save and next leads to the next colony of the round, not past it`() {
        composeRule.waitForText("Obstwiese")
        composeRule.onNode(hasText("Obstwiese")).performClick()
        composeRule.waitForText(text(HivesR.string.hives_start_round))
        composeRule.onNode(hasText(text(HivesR.string.hives_start_round))).performClick()
        composeRule.waitForText(text(InspectionsR.string.inspections_round_position, 1, 2))

        composeRule.onNode(hasText(text(InspectionsR.string.inspections_round_save_next))).performScrollTo().performClick()

        composeRule.waitForText(text(InspectionsR.string.inspections_round_position, 2, 2))
        composeRule.onNode(hasText("Akazie")).assertExists()
    }
}
