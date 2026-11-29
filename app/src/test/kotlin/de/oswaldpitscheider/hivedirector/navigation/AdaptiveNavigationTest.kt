package de.oswaldpitscheider.hivedirector.navigation

import android.view.ViewGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.MainActivity
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.waitForText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import de.oswaldpitscheider.hivedirector.feature.settings.R as SettingsR

// LS-01, LS-02: the areas in a bottom bar in a compact window, in a navigation rail from medium width.
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class AdaptiveNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    private fun tab(resId: Int): SemanticsNodeInteraction =
        composeRule.onNode(hasText(text(resId)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    /** The scan button shown; the navigation suite also composes it for the bar's position without placing it. */
    private fun scanButton(): SemanticsNodeInteraction {
        val all = composeRule.onAllNodesWithContentDescription(text(R.string.app_scan_hive))
        return List(all.fetchSemanticsNodes().size) { all[it] }.single { runCatching { it.assertIsDisplayed() }.isSuccess }
    }

    /** Opens the settings, a screen below the start screen of "More". */
    private fun openSettings() {
        tab(R.string.app_nav_more).performClick()
        composeRule.onNode(hasText(text(R.string.app_more_settings))).performClick()
        composeRule.waitForText(text(SettingsR.string.settings_reminder_time))
    }

    @Test
    @Config(qualifiers = "w360dp-h720dp")
    fun `LS-01 in a compact window the areas are in the bottom bar, as before`() {
        val bees = tab(R.string.app_nav_bees).getUnclippedBoundsInRoot()
        val due = tab(R.string.app_nav_due).getUnclippedBoundsInRoot()

        assertTrue("$due", due.top > 600.dp)
        assertEquals(bees.top, due.top)
        assertTrue(due.left >= bees.right)
    }

    @Test
    @Config(qualifiers = "w360dp-h720dp")
    fun `LF-10 in a compact window the bottom bar makes way while the keyboard is open`() {
        openSettings()
        tab(R.string.app_nav_due).assertIsDisplayed()

        composeRule.runOnIdle {
            val content = composeRule.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
            val keyboard = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 800))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(content, keyboard)
        }

        tab(R.string.app_nav_due).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun `LS-01 from medium width the areas are in a navigation rail at the left edge, in the same order`() {
        val bees = tab(R.string.app_nav_bees).getUnclippedBoundsInRoot()
        val due = tab(R.string.app_nav_due).getUnclippedBoundsInRoot()
        val more = tab(R.string.app_nav_more).getUnclippedBoundsInRoot()

        assertTrue("$due", due.right < 120.dp)
        assertEquals(bees.left, due.left)
        assertTrue(bees.bottom <= due.top && due.bottom <= more.top)
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun `LS-01 in the rail, tapping the active area returns to its start screen`() {
        openSettings()

        tab(R.string.app_nav_more).performClick()

        composeRule.waitForText(text(R.string.app_more_about))
        composeRule.onNode(hasText(text(SettingsR.string.settings_reminder_time))).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `LS-03 next to the rail a screen uses at most 640 dp, centred in the space beside it`() {
        val rail = tab(R.string.app_nav_more).getUnclippedBoundsInRoot()
        openSettings()

        val row = composeRule.onNode(hasText(text(SettingsR.string.settings_reminder_time)), useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        assertTrue("$row", row.left >= rail.right + (1000.dp - rail.right - 640.dp) / 2)
        assertTrue("$row", row.right <= 1000.dp - (1000.dp - rail.right - 640.dp) / 2)
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun `LS-02 with the rail the scan button sits at the top of the rail, on the start screens only`() {
        val scan = scanButton().getUnclippedBoundsInRoot()
        val bees = tab(R.string.app_nav_bees).getUnclippedBoundsInRoot()

        assertTrue("$scan", scan.right < 120.dp)
        assertTrue(scan.bottom <= bees.top)

        openSettings()

        composeRule.onAllNodesWithContentDescription(text(R.string.app_scan_hive)).assertCountEquals(0)
    }
}
