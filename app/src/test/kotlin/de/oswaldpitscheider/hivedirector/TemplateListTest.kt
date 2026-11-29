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
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateInput
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.templates.R as TemplatesR

/** TP-24: a quick action shows a bolt in the template list, which has no checkboxes; the switch is in the form. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp")
class TemplateListTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var templates: TemplateRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.seed {
            templates.create(TemplateInput("Weekly", quickAction = true, content = TaskTemplateInput("Weekly", dueInDays = 7)))
            templates.create(TemplateInput("Monthly", content = TaskTemplateInput("Monthly", dueInDays = 30)))
        }
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    private fun openList() {
        composeRule.waitFor(hasText(text(R.string.app_nav_more)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
        composeRule.waitFor(hasText(text(R.string.app_more_templates))).performClick()
        composeRule.waitForText("Weekly")
    }

    @Test
    fun `TP-24 only a quick action shows a bolt in the template list, and the list has no checkboxes`() {
        openList()

        composeRule.onAllNodes(hasContentDescription(text(TemplatesR.string.templates_quick_action))).assertCountEquals(1)
        composeRule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)).assertCountEquals(0)
    }

    @Test
    fun `TP-24 the mark is a switch in the form of the template`() {
        openList()

        composeRule.onNode(hasText("Weekly")).performClick()

        composeRule.waitFor(hasText("Show as quick action"))
        composeRule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)).assertCountEquals(1)
    }
}
