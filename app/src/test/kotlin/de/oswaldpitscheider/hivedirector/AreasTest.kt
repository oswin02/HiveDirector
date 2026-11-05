package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR

/**
 * The areas of the bottom bar (LO-05, LO-14, LO-15, LO-17, ADR 0054) with one apiary, where the area "Apiaries" used
 * to show the colony list: each area shows what its name says.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class AreasTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var apiaries: ApiaryRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.seed { apiaries.create(ApiaryInput(name = "Hiebler")) }
    }

    @Test
    fun `LO-14 the app opens on the colonies of all apiaries, with no symbols for apiaries and hives`() {
        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_colony_add)))

        composeRule.onAllNodes(hasContentDescription(text(HivesR.string.hives_apiaries))).assertCountEquals(0)
        composeRule.onAllNodes(hasContentDescription(text(HivesR.string.hives_hives))).assertCountEquals(0)
    }

    @Test
    fun `LO-15 the area apiaries shows the apiary overview also with one apiary`() {
        tab(R.string.nav_apiaries).performClick()

        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_apiary_add)))
        composeRule.waitForText("Hiebler")
    }

    @Test
    fun `LO-17 the hives are listed under More`() {
        tab(R.string.nav_more).performClick()
        composeRule.waitFor(hasText(text(R.string.more_hives))).performClick()

        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_hive_add)))
    }

    private fun tab(label: Int) = composeRule.waitFor(hasText(text(label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    private fun text(resId: Int) = composeRule.activity.getString(resId)
}
