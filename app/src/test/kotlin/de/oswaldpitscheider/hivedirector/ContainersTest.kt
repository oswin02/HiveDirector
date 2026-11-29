package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.harvest.R as HarvestR
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR

/** HV-26, HV-27, HV-31, HV-32, QR-43, QR-44: containers of the honey harvest, their labels, tasks and emptying them. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp")
class ContainersTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var containers: HarvestContainerRepository

    @Inject
    lateinit var harvest: HarvestRepository

    @Inject
    lateinit var tasks: TaskRepository

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    private fun openHarvest() {
        composeRule.waitFor(hasText(text(R.string.app_nav_more)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
        composeRule.waitFor(hasText(text(R.string.app_more_harvest))).performClick()
    }

    @Test
    fun `HV-26 QR-43 QR-44 the containers are listed under the honey harvest, with the symbols for adding them and for their labels`() {
        composeRule.seed { containers.create(HarvestContainerInput("Eimer 1")) }
        openHarvest()
        composeRule.waitFor(hasText(text(HarvestR.string.harvest_containers))).performClick()

        composeRule.waitForText("Eimer 1")
        composeRule.waitForText(text(HarvestR.string.harvest_container_free))
        composeRule.waitFor(hasContentDescription(text(HarvestR.string.harvest_container_add)))
        composeRule.waitFor(hasContentDescription(text(HarvestR.string.harvest_container_labels_in_advance)))
    }

    @Test
    fun `HV-26 HV-27 a batch in a container shows it, emptying frees the container and the batch keeps it`() {
        composeRule.seed {
            val bucket = (containers.create(HarvestContainerInput("Eimer 1")) as de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult.Saved).value
            harvest.createBatch(HarvestBatchInput("2026-07-A", LocalDate.now(), containerId = bucket.meta.id))
        }
        openHarvest()
        composeRule.waitForText("2026-07-A")
        composeRule.onNode(hasText("2026-07-A")).performClick()
        composeRule.waitForText("Eimer 1")

        composeRule.onNode(hasText(text(HarvestR.string.harvest_batch_container_empty))).performScrollTo().performClick()

        composeRule.waitForText("emptied on")
        composeRule.onAllNodes(hasText(text(HarvestR.string.harvest_batch_container_empty))).assertCountEquals(0)
    }

    @Test
    fun `HV-31 HV-32 a tapped container shows its batch and open tasks, adds a task, and the batch shows them too`() {
        composeRule.seed {
            val bucket = (containers.create(HarvestContainerInput("Eimer 1")) as WriteResult.Saved).value
            harvest.createBatch(HarvestBatchInput("2026-07-A", LocalDate.now(), containerId = bucket.meta.id))
            tasks.create(TaskInput(containerId = bucket.meta.id, dueDate = LocalDate.of(2030, 1, 1), title = "Rühren"))
        }
        openHarvest()
        composeRule.waitFor(hasText(text(HarvestR.string.harvest_containers))).performClick()
        composeRule.waitForText("Eimer 1")
        composeRule.onNode(hasText("Eimer 1")).performClick()

        composeRule.waitForText("Rühren")
        composeRule.onNode(hasText(composeRule.activity.getString(HarvestR.string.harvest_container_in_use, "2026-07-A"))).assertExists()
        composeRule.onNode(hasText(composeRule.activity.getString(HarvestR.string.harvest_container_in_use, "2026-07-A"))).performClick()
        composeRule.waitForText("Rühren")
        composeRule.onNode(hasText(text(RemindersR.string.reminders_task_add))).performScrollTo().performClick()

        composeRule.waitForText(text(RemindersR.string.reminders_task_new))
        composeRule.onNode(hasText("Eimer 1")).assertExists()
    }
}
