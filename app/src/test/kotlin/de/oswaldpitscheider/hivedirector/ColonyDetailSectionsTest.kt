package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import de.oswaldpitscheider.hivedirector.core.data.RandomIdGenerator
import de.oswaldpitscheider.hivedirector.core.data.di.SystemSourcesModule
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.repository.CombChangeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.FeedingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.CombChangeInput
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateInput
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR
import de.oswaldpitscheider.hivedirector.feature.templates.R as TemplatesR

/** HM-41, HM-42, HM-44, HM-45: the order of the colony detail's parts, which come from several features, and "Show all". */
@HiltAndroidTest
@UninstallModules(SystemSourcesModule::class)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ColonyDetailSectionsTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** A fixed day in the middle of the year: with the real date, the feedings of "this year" (FD-10) lie in the last one in early January. */
    private val today = LocalDate.of(2026, 6, 15)

    /** Each reading is a millisecond later, so records keep their order. */
    @BindValue
    @JvmField
    val clock: Clock = AtomicLong().let { readings ->
        val start = today.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant()
        Clock { start.plusMillis(readings.getAndIncrement()) }
    }

    @BindValue
    @JvmField
    val ids: IdGenerator = RandomIdGenerator

    @Inject
    lateinit var hives: HiveRepository

    @Inject
    lateinit var colonies: ColonyRepository

    @Inject
    lateinit var inspections: InspectionRepository

    @Inject
    lateinit var tasks: TaskRepository

    @Inject
    lateinit var combs: CombChangeRepository

    @Inject
    lateinit var feedings: FeedingRepository

    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var templates: TemplateRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.seed {
            val hive = (hives.create(HiveInput(number = "V-1")) as WriteResult.Saved<Hive>).value
            val linde = (colonies.create(ColonyInput(name = "Linde"), Placing(hive.meta.id, today.minusYears(2))) as WriteResult.Saved<Colony>).value
            tasks.create(TaskInput(colonyId = linde.meta.id, dueDate = today, title = "Futter geben"))
            // Six inspections and the placement, two more entries than "Recent" shows; the oldest two years ago.
            listOf(730L, 90L, 60L, 30L, 14L, 7L).forEach { inspections.create(InspectionInput(linde.meta.id, today.minusDays(it))) }
            // CB-07: two honey supers put on, one drone frame hung in and taken out again.
            combs.create(CombChangeInput(linde.meta.id, today.minusDays(40), CombChanges(honeySupers = 2, droneFrames = 1)))
            combs.create(CombChangeInput(linde.meta.id, today.minusDays(20), CombChanges(droneFrames = -1)))
            // FD-10: 5 litres of sugar syrup and 2.5 kilograms of fondant this year.
            feedings.create(FeedingInput(linde.meta.id, today.minusDays(10), FeedKind.SYRUP_3_2, amountMilli = 5_000))
            feedings.create(FeedingInput(linde.meta.id, today.minusDays(5), FeedKind.FONDANT, amountMilli = 2_500))
        }
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    private fun top(text: String) = composeRule.onAllNodes(hasText(text)).onFirst().getUnclippedBoundsInRoot().top

    @Test
    fun `HM-41 HM-44 HM-45 the actions first, then the open tasks, the recent entries, the facts and the placements, with show all for older entries`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()
        composeRule.waitForText("Futter geben")

        val order = listOf(
            text(InspectionsR.string.inspections_add),
            text(RemindersR.string.reminders_colony_tasks),
            text(HivesR.string.hives_colony_recent),
            text(HivesR.string.hives_colony_hive),
            text(HivesR.string.hives_colony_history),
        ).map(::top)
        assertTrue("parts in the order of HM-41: $order", order.zipWithNext().all { (a, b) -> a < b })
        // HM-44: treatment and task are added from the actions.
        composeRule.onNode(hasText(text(RemindersR.string.reminders_colony_action_treatment))).assertExists()

        // HM-42: "Show all" opens the colony history, grouped by year.
        composeRule.onAllNodes(hasText(text(UiR.string.core_ui_show_all))).onFirst().performScrollTo().performClick()
        composeRule.waitForText(text(HivesR.string.hives_colony_full_history))
        // The list builds only its visible rows; the oldest year is further down.
        val oldest = today.minusDays(730).year.toString()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(oldest))
        composeRule.onNode(hasText(oldest)).assertExists()
    }

    @Test
    fun `CB-01 CB-07 the actions have Combs and boxes, which opens its form, and the colony shows its honey supers`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()
        composeRule.waitForText(composeRule.activity.getString(InspectionsR.string.inspections_honey_supers_count, 2))

        // CB-07: no drone frame is left, so none is shown.
        composeRule.onNode(hasText(composeRule.activity.getString(InspectionsR.string.inspections_drone_frames_count, 0))).assertDoesNotExist()
        // The button comes before the entries of "Recent" with the same name.
        composeRule.onAllNodes(hasText(text(InspectionsR.string.inspections_combs_action))).onFirst().performClick()
        composeRule.waitForText(text(InspectionsR.string.inspections_combs_hint))
    }

    @Test
    fun `FD-03 FD-10 the actions have Feeding, which opens its form, and the colony shows what it was fed this year`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()
        val kilograms = java.text.NumberFormat.getNumberInstance(composeRule.activity.resources.configuration.locales[0]).format(2.5)
        val fed = composeRule.activity.getString(InspectionsR.string.inspections_fed_in, today.year, "5 l · $kilograms kg")
        composeRule.waitForText(fed)

        // The button comes before the entries of "Recent" with the same name.
        composeRule.onAllNodes(hasText(text(InspectionsR.string.inspections_feeding_action))).onFirst().performClick()
        composeRule.waitForText(text(InspectionsR.string.inspections_feeding_feed))
    }

    @Test
    fun `FD-14 Feeding is there in the simplified and in the extended view`() {
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()
        composeRule.waitForText(text(InspectionsR.string.inspections_feeding_action))

        composeRule.seed { settings.setExtendedView(true) }

        composeRule.waitForText(text(InspectionsR.string.inspections_feeding_action))
        composeRule.onAllNodes(hasText(text(InspectionsR.string.inspections_feeding_action))).onFirst().assertExists()
    }

    @Test
    @Config(qualifiers = "w360dp-h720dp")
    fun `LS-02 TP-11 in a compact window the message with Undo appears above the floating scan button`() {
        composeRule.seed {
            templates.create(TemplateInput("Kontrolle", quickAction = true, content = TaskTemplateInput(title = "Kontrolle", dueInDays = 7)))
        }
        composeRule.waitForText("Linde")
        composeRule.onNode(hasText("Linde")).performClick()
        composeRule.waitForText("Kontrolle")
        composeRule.onAllNodes(hasText("Kontrolle")).onFirst().performScrollTo().performClick()
        composeRule.waitForText(text(TemplatesR.string.templates_undo))

        val undo = composeRule.onNode(hasText(text(TemplatesR.string.templates_undo))).getUnclippedBoundsInRoot()
        val scanButtons = composeRule.onAllNodesWithContentDescription(text(R.string.app_scan_hive))
        // The navigation suite also composes the button for the bar's position without placing it.
        val scan = List(scanButtons.fetchSemanticsNodes().size) { scanButtons[it] }
            .single { runCatching { it.assertIsDisplayed() }.isSuccess }
            .getUnclippedBoundsInRoot()
        assertTrue("Undo $undo, scan button $scan", undo.bottom <= scan.top)
    }
}
