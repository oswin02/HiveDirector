package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR

/** LF-20: "Labels in advance" is a symbol in the top bar of the hive list, not an entry of the list. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp")
class HiveListBarTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var hives: HiveRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.seed { hives.create(HiveInput(number = "V-1", name = "Big blue")) }
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    @Test
    fun `LF-20 labels in advance is a symbol in the top bar of the hive list`() {
        composeRule.waitFor(hasText(text(R.string.app_nav_more)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
        composeRule.waitFor(hasText(text(R.string.app_more_hives))).performClick()
        composeRule.waitForText("Big blue")

        val symbol = composeRule.onNode(hasContentDescription(text(HivesR.string.hives_labels_in_advance)))

        assertTrue("in the top bar", symbol.getUnclippedBoundsInRoot().top < 120.dp)
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_labels_in_advance))).assertCountEquals(0)
    }
}
