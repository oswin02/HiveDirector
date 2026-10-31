package de.oswaldpitscheider.hivedirector

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR

/**
 * Renders the README screenshots (ADR 0020). `./gradlew test` only renders the screens;
 * `./gradlew recordScreenshots` writes them to docs/screenshots/ before every tag.
 * Add a step here when a new screen is worth showing.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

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

    @Inject
    lateinit var inspections: InspectionRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        // Unit tests only run on the debug build; the README shows the name of the released app.
        composeRule.runOnUiThread { composeRule.activity.title = RELEASE_APP_NAME }
    }

    @Test
    @Config(qualifiers = "+de")
    fun german() = tour(
        "de",
        listOf(
            ApiaryInput(name = "Obstwiese", locationText = "Hinter dem Hof, am Bach", latitude = 46.7152, longitude = 11.6562),
            ApiaryInput(name = "Waldrand", locationText = "Forstweg, nach der Schranke"),
            ApiaryInput(name = "Almwiese", locationText = "Bei der Hütte, 1600 m", notes = "Nur Juni bis August"),
        ),
        listOf(
            HiveInput(number = "V-2026-01", name = "Große Blaue"),
            HiveInput(number = "V-2026-02"),
            HiveInput(number = "V-2019-07", name = "Alte Holzbeute", status = HiveStatus.RETIRED),
        ),
        listOf(
            ColonyInput(name = "Linde", queenYear = 2025, queenMarked = true, origin = ColonyOrigin.SPLIT, originNotes = "Aus Akazie"),
            ColonyInput(name = "Akazie", queenYear = 2026, origin = ColonyOrigin.SWARM),
            ColonyInput(name = "Waldhonig", queenYear = 2024),
        ),
        inspectionNotes = "Sanftmütig, viel Pollen eingetragen",
    )

    @Test
    @Config(qualifiers = "+en")
    fun english() = tour(
        "en",
        listOf(
            ApiaryInput(name = "Orchard", locationText = "Behind the farm, by the stream", latitude = 46.7152, longitude = 11.6562),
            ApiaryInput(name = "Forest edge", locationText = "Forest road, past the gate"),
            ApiaryInput(name = "Mountain meadow", locationText = "Near the hut, 1600 m", notes = "June to August only"),
        ),
        listOf(
            HiveInput(number = "V-2026-01", name = "Big blue"),
            HiveInput(number = "V-2026-02"),
            HiveInput(number = "V-2019-07", name = "Old wooden hive", status = HiveStatus.RETIRED),
        ),
        listOf(
            ColonyInput(name = "Linden", queenYear = 2025, queenMarked = true, origin = ColonyOrigin.SPLIT, originNotes = "From Acacia"),
            ColonyInput(name = "Acacia", queenYear = 2026, origin = ColonyOrigin.SWARM),
            ColonyInput(name = "Forest honey", queenYear = 2024),
        ),
        inspectionNotes = "Calm, bringing in lots of pollen",
    )

    /**
     * Fills the app with [sample] apiaries, [hiveSample] hives (all in the first apiary) and [colonySample]
     * colonies (the first ones placed in the active hives, the last one without a hive) and two inspections of the
     * first colony, the latest with [inspectionNotes], then captures the screens.
     */
    private fun tour(
        locale: String,
        sample: List<ApiaryInput>,
        hiveSample: List<HiveInput>,
        colonySample: List<ColonyInput>,
        inspectionNotes: String,
    ) {
        runBlocking {
            val home = sample.map { apiaries.create(it) }.first() as WriteResult.Saved
            val activeHives = hiveSample
                .map { hives.create(it.copy(apiaryId = home.value.meta.id)) as WriteResult.Saved }
                .filter { it.value.status == HiveStatus.ACTIVE }
            val created = colonySample.mapIndexed { index, colony ->
                colonies.create(colony, activeHives.getOrNull(index)?.let { Placing(it.value.meta.id) }) as WriteResult.Saved
            }
            val today = LocalDate.now()
            val first = created.first().value.meta.id
            inspections.create(InspectionInput(first, today.minusDays(12), strength = 3, broodFrames = 5, queenSeen = false, foodStores = 2))
            inspections.create(
                InspectionInput(
                    colonyId = first,
                    date = today.minusDays(4),
                    strength = 4,
                    broodFrames = 7,
                    eggsSeen = true,
                    openBroodSeen = true,
                    cappedBroodSeen = true,
                    queenSeen = true,
                    queenCells = QueenCells.PLAY_CUPS,
                    foodStores = 3,
                    notes = inspectionNotes,
                ),
            )
        }
        val first = sample.first().name!!

        clickText(R.string.nav_more)
        capture(locale, "1-more")

        clickText(R.string.more_apiaries)
        composeRule.waitForText(first)
        capture(locale, "2-apiaries")

        composeRule.onNode(hasText(first)).performClick()
        composeRule.waitForText(sample.first().locationText!!)
        capture(locale, "3-apiary-edit")

        val firstHive = hiveSample.first()
        clickText(R.string.nav_hives)
        composeRule.waitForText(firstHive.number)
        capture(locale, "4-hives")

        composeRule.onNode(hasText(firstHive.name!!, substring = true)).performClick()
        composeRule.waitForText(first)
        capture(locale, "5-hive-detail")

        val firstColony = colonySample.first().name!!
        clickText(R.string.nav_colonies)
        composeRule.waitForText(firstColony)
        capture(locale, "6-colonies")

        composeRule.onNode(hasText(firstColony)).performClick()
        composeRule.waitForText(colonySample.first().originNotes!!)
        capture(locale, "7-colony-detail")

        val latest = composeRule.activity.getString(InspectionsR.string.inspections_summary_strength, 4)
        composeRule.onNode(hasText(latest, substring = true)).performScrollTo().performClick()
        composeRule.waitForText(inspectionNotes)
        capture(locale, "8-inspection-edit")
    }

    private fun clickText(resId: Int) {
        composeRule.onNode(hasText(composeRule.activity.getString(resId))).performClick()
        composeRule.waitForIdle()
    }

    private fun capture(locale: String, name: String) {
        composeRule.onRoot().captureRoboImage(File(screenshotDir, "$locale-$name.png").path)
    }

    private companion object {
        const val RELEASE_APP_NAME = "HiveDirector"

        // Set by app/build.gradle.kts; points to docs/screenshots/.
        val screenshotDir = File(System.getProperty("hivedirector.screenshotDir") ?: "build/screenshots")
    }
}

@OptIn(ExperimentalTestApi::class)
private fun AndroidComposeTestRule<*, out ComponentActivity>.waitForText(text: String) {
    // Room delivers on its own executor, which the Compose idling does not track.
    waitUntilAtLeastOneExists(hasText(text, substring = true), timeoutMillis = 5_000)
}
