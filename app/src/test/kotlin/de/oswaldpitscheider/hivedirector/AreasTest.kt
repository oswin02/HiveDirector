package de.oswaldpitscheider.hivedirector

import de.oswaldpitscheider.hivedirector.core.model.ViewMode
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

    @Inject
    lateinit var viewMode: ViewMode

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
        view(R.string.app_nav_apiaries).performClick()

        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_apiary_add)))
        composeRule.waitForText("Hiebler")
    }

    @Test
    fun `LO-05 BU-02 the bar has Bees, Due, Breeding and More, Business in the extended view, and the switch of Bees is at the top`() {
        view(R.string.app_nav_colonies).assertExists()
        view(R.string.app_nav_apiaries).assertExists()
        listOf(R.string.app_nav_bees, R.string.app_nav_due, R.string.app_nav_breeding, R.string.app_nav_more).forEach { tab(it).assertExists() }
        // BU-17: a new installation starts in the simplified view.
        // The bar starts with the extended view until the stored view is read (Room and DataStore are not tracked by the
        // Compose idling), so the test waits for the business tab to go instead of checking at once.
        val businessTab = hasText(text(R.string.app_nav_business)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        composeRule.waitUntil(timeoutMillis = 30_000) { composeRule.onAllNodes(businessTab).fetchSemanticsNodes().isEmpty() }
        composeRule.onAllNodes(businessTab).assertCountEquals(0)
        // Not runBlocking: another reader of the view may still be storing its first value, which needs the main thread (#272).
        composeRule.seed { viewMode.setExtended(true) }
        tab(R.string.app_nav_business).assertExists()
        composeRule.onAllNodes(hasText(text(R.string.app_nav_colonies)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).assertCountEquals(0)
        composeRule.onAllNodes(hasText(text(R.string.app_nav_apiaries)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).assertCountEquals(0)
    }

    @Test
    fun `LO-15 the switch is only on the start screens, not on the colonies of an apiary`() {
        view(R.string.app_nav_apiaries).performClick()
        composeRule.waitForText("Hiebler")
        composeRule.onNode(hasText("Hiebler")).performClick()

        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_colony_add)))
        composeRule.onAllNodes(hasText(text(R.string.app_nav_colonies)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).assertCountEquals(0)
    }

    @Test
    fun `CF-01 CF-15 the area Breeding lists queens, colony formation and formed colonies`() {
        tab(R.string.app_nav_breeding).performClick()

        composeRule.waitForText(text(R.string.app_breeding_queens))
        composeRule.waitForText(text(R.string.app_breeding_formation))
        composeRule.waitForText(text(R.string.app_breeding_formed))
    }

    @Test
    fun `LO-17 the hives are listed under More`() {
        tab(R.string.app_nav_more).performClick()
        composeRule.waitFor(hasText(text(R.string.app_more_hives))).performClick()

        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_hive_add)))
    }

    /** A view of the switch of Bees. */
    private fun view(label: Int) = composeRule.waitFor(hasText(text(label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))

    private fun tab(label: Int) = composeRule.waitFor(hasText(text(label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    private fun text(resId: Int) = composeRule.activity.getString(resId)
}
