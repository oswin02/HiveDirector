package de.oswaldpitscheider.hivedirector

import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.UninstallModules
import de.oswaldpitscheider.hivedirector.core.data.di.SystemSourcesModule
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import org.junit.Assert.assertEquals
import android.Manifest
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.FormationHive
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.KoerungRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.BreedingAssessmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.KoerungResultInput
import de.oswaldpitscheider.hivedirector.core.model.validation.NeedleTestInput
import kotlin.random.Random
import de.oswaldpitscheider.hivedirector.core.model.repository.TimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TripRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VehicleRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.TimeEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TripInput
import de.oswaldpitscheider.hivedirector.core.model.validation.VehicleInput
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.PersonInput
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ContactInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestExtractionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestRemovalInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.harvest.R as HarvestR
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR
import de.oswaldpitscheider.hivedirector.feature.queens.R as QueensR
import de.oswaldpitscheider.hivedirector.feature.settings.R as SettingsR
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR
import de.oswaldpitscheider.hivedirector.feature.labels.R as LabelsR
import de.oswaldpitscheider.hivedirector.feature.about.R as AboutR
import de.oswaldpitscheider.hivedirector.feature.sync.R as SyncR
import de.oswaldpitscheider.hivedirector.feature.time.R as TimeR
import de.oswaldpitscheider.hivedirector.feature.logbook.R as LogbookR
import de.oswaldpitscheider.hivedirector.feature.evaluations.R as EvaluationsR
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * Renders the README and store screenshots (ADR 0020). `./gradlew test` only renders the screens;
 * `./gradlew recordScreenshots` writes them to docs/screenshots/<locale>/<device>/ (ADR 0124) and copies the store
 * selection to fastlane/ (see app/build.gradle.kts).
 * Add a step here when a new screen is worth showing.
 */
@HiltAndroidTest
@UninstallModules(SystemSourcesModule::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// 360 × 720 dp at xxhdpi gives 1080 × 2160 pixels: Google Play allows at most an aspect ratio of 2:1.
@Config(application = HiltTestApplication::class, qualifiers = "w360dp-h720dp-xxhdpi")
class ScreenshotTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** Every recording runs on [SCREENSHOT_DAY] from ten o'clock on; each reading is a millisecond later, so records keep their order. */
    @BindValue
    @JvmField
    val clock: Clock = AtomicLong().let { readings ->
        val start = SCREENSHOT_DAY.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant()
        Clock { start.plusMillis(readings.getAndIncrement()) }
    }

    /** The same IDs in every recording, because the QR codes show them. */
    @BindValue
    @JvmField
    val ids: IdGenerator = AtomicLong().let { count -> IdGenerator { UUID(SCREENSHOT_ID_BITS, Long.MIN_VALUE + count.incrementAndGet()) } }

    @Inject
    lateinit var apiaries: ApiaryRepository

    @Inject
    lateinit var hives: HiveRepository

    @Inject
    lateinit var colonies: ColonyRepository

    @Inject
    lateinit var inspections: InspectionRepository

    @Inject
    lateinit var treatments: TreatmentRepository

    @Inject
    lateinit var tasks: TaskRepository

    @Inject
    lateinit var harvest: HarvestRepository

    @Inject
    lateinit var persons: PersonRepository

    @Inject
    lateinit var removals: HarvestRemovalRepository

    @Inject
    lateinit var extractions: HarvestExtractionRepository

    @Inject
    lateinit var containers: HarvestContainerRepository

    @Inject
    lateinit var templates: TemplateRepository

    @Inject
    lateinit var timeEntries: TimeEntryRepository

    @Inject
    lateinit var vehicles: VehicleRepository

    @Inject
    lateinit var trips: TripRepository

    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var contacts: ContactRepository

    @Inject
    lateinit var queens: QueenRepository

    @Inject
    lateinit var koerung: KoerungRepository

    @Inject
    lateinit var assessments: BreedingAssessmentRepository

    @Inject
    lateinit var varroaTests: VarroaTestRepository

    @Inject
    lateinit var formations: ColonyFormationRepository

    @Inject
    lateinit var database: HiveDirectorDatabase

    /** Texts of the treatment and tasks in the sample, per language. */
    private data class CareSample(
        val product: String,
        val dose: String,
        val colonyTask: String,
        val generalTask: String,
        val honeyType: String,
        /** TP-01: names of two templates; the task template is named like the colony task. */
        val treatmentTemplate: String,
        val inspectionTemplate: String,
        /** HV-26: the name of the container of the batch. */
        val container: String,
        /** TT-02, VL-02: what the sample hours and trip are about. */
        val purpose: String,
        /** VL-02: where the sample trip goes. */
        val destination: String,
        /** AC-01: the notes of the contact of the first apiary. */
        val contactNotes: String,
    )

    @Before
    fun setUp() {
        hiltRule.inject()
        // Unit tests only run on the debug build; the README shows the name of the released app.
        composeRule.runOnUiThread { composeRule.activity.title = RELEASE_APP_NAME }
        // The Due tab shows its list, as for users who allowed notifications.
        shadowOf(composeRule.activity.application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun `ADR 0114 the tour runs on a fixed day with the same ids in every recording`() {
        assertEquals(SCREENSHOT_DAY, clock.now().atZone(ZoneId.systemDefault()).toLocalDate())
        assertEquals(SCREENSHOT_ID_BITS, ids.newId().mostSignificantBits)
    }

    @Test
    @Config(qualifiers = "+de")
    fun german() = germanTour()

    @Test
    @Config(qualifiers = "+en")
    fun english() = englishTour()

    // LS-06: the store selection on a 7-inch and a 10-inch tablet, with the navigation rail.
    @Test
    @Config(qualifiers = "de-w600dp-h960dp-xhdpi")
    fun `LS-06 German on a 7-inch tablet`() = tablet("tablet7", ::germanTour)

    @Test
    @Config(qualifiers = "en-w600dp-h960dp-xhdpi")
    fun `LS-06 English on a 7-inch tablet`() = tablet("tablet7", ::englishTour)

    @Test
    @Config(qualifiers = "de-w800dp-h1280dp-xhdpi")
    fun `LS-06 German on a 10-inch tablet`() = tablet("tablet10", ::germanTour)

    @Test
    @Config(qualifiers = "en-w800dp-h1280dp-xhdpi")
    fun `LS-06 English on a 10-inch tablet`() = tablet("tablet10", ::englishTour)

    /** Runs [tour] up to the last picture of the store selection and keeps only these, named `<locale>/<size>/<screen>.png` (ADR 0124). */
    private fun tablet(size: String, tour: () -> Unit) {
        device = size
        onlyShots = STORE_SHOTS
        try {
            tour()
        } catch (_: TourDone) {
            // The tablet tour stops after its last picture; the rest of the tour would only add waiting time (#155).
        }
    }

    private class TourDone : RuntimeException()
    private val pending = mutableSetOf<String>()

    private var device = "phone"
    private var onlyShots: Set<String>? = null

    private fun germanTour() = tour(
        "de",
        listOf(
            ApiaryInput(name = "Apfelhof", locationText = "Hinter dem Hof, am Bach", latitude = 46.7152, longitude = 11.6562),
            ApiaryInput(name = "Bachtal", locationText = "Am Bach, hinter der Mühle"),
            ApiaryInput(name = "Hochmoos", locationText = "Bei der Hütte, 1600 m", notes = "Nur Juni bis August"),
            ApiaryInput(name = "Kastanienhain", locationText = "Oberhalb der Kirche"),
            ApiaryInput(name = "Mühlbichl", locationText = "Forstweg, nach der Schranke"),
            ApiaryInput(name = "Sonnenhang", locationText = "Südhang, Weinberg Rieder"),
            ApiaryInput(name = "Waldrand", locationText = "Am Waldrand, Feldweg links"),
            ApiaryInput(name = "Weinberg", locationText = "Zwischen den Reben, Zufahrt von oben"),
        ),
        listOf(HiveInput(number = "V-2026-001", name = "Große Blaue"), HiveInput(number = "V-2026-002"), HiveInput(number = "V-2026-003")),
        listOf(
            ColonyInput(name = "Linde", origin = ColonyOrigin.SPLIT, originNotes = "Aus Akazie"),
            ColonyInput(name = "Akazie", origin = ColonyOrigin.SWARM),
            ColonyInput(name = "Waldhonig"),
        ),
        inspectionNotes = "Sanftmütig, viel Pollen eingetragen",
        care = CareSample("Oxalsäure", "50 ml träufeln", "Honigraum aufsetzen", "Gläser bestellen", "Blütenhonig", "Träufeln", "Kurze Durchsicht", "Eimer 1", "Honig ausliefern", "Hofladen Brixen", "Besitzerin der Wiese, Schlüssel für das Tor"),
        bulk = BulkSample(
            colonyNames = listOf("Kastanie", "Raps", "Sonnenblume", "Heide", "Löwenzahn", "Klee", "Ahorn", "Robinie", "Himbeere", "Brombeere", "Weide", "Birke"),
            taskTitles = listOf("Königin zeichnen", "Ableger bilden", "Futterkontrolle", "Varroa-Test machen", "Schwarmkontrolle", "Waben einschmelzen", "Beuten streichen", "Stand mähen"),
            extraPeople = listOf("Lukas", "Elena"),
            honeyTypes = listOf("Waldhonig", "Akazienhonig"),
            trips = listOf("Stand Bachtal", "Stand Hochmoos", "Raiffeisen Lager", "Stand Weinberg", "Imkerbedarf Bozen", "Stand Sonnenhang"),
        ),
    )

    private fun englishTour() = tour(
        "en",
        listOf(
            ApiaryInput(name = "Apple farm", locationText = "Behind the farm, by the stream", latitude = 46.7152, longitude = 11.6562),
            ApiaryInput(name = "Creek valley", locationText = "By the stream, behind the mill"),
            ApiaryInput(name = "High moor", locationText = "Near the hut, 1600 m", notes = "June to August only"),
            ApiaryInput(name = "Chestnut grove", locationText = "Above the church"),
            ApiaryInput(name = "Mill hill", locationText = "Forest road, past the gate"),
            ApiaryInput(name = "Sunny slope", locationText = "South slope, Rieder vineyard"),
            ApiaryInput(name = "Forest edge", locationText = "At the forest edge, track on the left"),
            ApiaryInput(name = "Vineyard", locationText = "Between the vines, access from above"),
        ),
        listOf(HiveInput(number = "V-2026-001", name = "Big blue"), HiveInput(number = "V-2026-002"), HiveInput(number = "V-2026-003")),
        listOf(
            ColonyInput(name = "Linden", origin = ColonyOrigin.SPLIT, originNotes = "From Acacia"),
            ColonyInput(name = "Acacia", origin = ColonyOrigin.SWARM),
            ColonyInput(name = "Forest honey"),
        ),
        inspectionNotes = "Calm, bringing in lots of pollen",
        care = CareSample("Oxalic acid", "50 ml trickled", "Add honey super", "Order jars", "Blossom honey", "Trickle", "Quick check", "Bucket 1", "Deliver honey", "Farm shop Brixen", "Owner of the meadow, has the key to the gate"),
        bulk = BulkSample(
            colonyNames = listOf("Chestnut", "Rapeseed", "Sunflower", "Heather", "Dandelion", "Clover", "Maple", "Locust", "Raspberry", "Blackberry", "Willow", "Birch"),
            taskTitles = listOf("Mark queen", "Make a split", "Check food stores", "Do a varroa test", "Swarm check", "Melt down combs", "Paint hives", "Mow the apiary"),
            extraPeople = listOf("Luke", "Elena"),
            honeyTypes = listOf("Forest honey", "Acacia honey"),
            trips = listOf("Creek valley apiary", "High moor apiary", "Feed store", "Vineyard apiary", "Beekeeping supplies", "Sunny slope apiary"),
        ),
    )

    /** What the generated part of the sample operation needs in words, per language. */
    private class BulkSample(
        val colonyNames: List<String>,
        val taskTitles: List<String>,
        val extraPeople: List<String>,
        /** Two more honey types, for the batches of the spring and of the summer. */
        val honeyTypes: List<String>,
        val trips: List<String>,
    )

    /**
     * Fills the app with [sample] apiaries, [hiveSample] hives (all in the first apiary) and [colonySample]
     * colonies (the first ones placed in the active hives, the last one without a hive) and four inspections of the
     * first colony, one of them last year, the latest with [inspectionNotes], a running treatment of the first colony and two tasks
     * from [care], then captures the screens.
     */
    private fun tour(
        locale: String,
        sample: List<ApiaryInput>,
        hiveSample: List<HiveInput>,
        colonySample: List<ColonyInput>,
        inspectionNotes: String,
        care: CareSample,
        bulk: BulkSample,
    ) {
        composeRule.seed {
            // WA-01, WA-02: three people, one of them no longer working; this phone is Hans'.
            val (hans, maria) = PEOPLE.map { (persons.create(PersonInput(it)) as WriteResult.Saved).value }
            val team = listOf(hans, maria) + bulk.extraPeople.map { (persons.create(PersonInput(it)) as WriteResult.Saved).value }
            persons.create(PersonInput("Sepp", active = false))
            settings.setMyPerson(hans.meta.id)
            // BU-02: the screenshots show the extended view with the business area and the breeding functions.
            settings.setExtendedView(true)
            // AC-05: the first apiary has a contact.
            val owner = (contacts.create(ContactInput(CONTACT_NAME, "+39 0471 123456", care.contactNotes)) as WriteResult.Saved).value
            // A realistic operation: 8 apiaries and 100 colonies in hives of mixed types, so the lists look like a larger beekeeping.
            val today = SCREENSHOT_DAY
            val rnd = Random(OPERATION_SEED)
            val perApiary = listOf(16, 14, 10, 14, 12, 12, 10, 12)
            val apiaryList = sample.mapIndexed { index, apiary -> apiaries.create(if (index == 0) apiary.copy(contactId = owner.meta.id) else apiary) as WriteResult.Saved }
            val home = apiaryList.first()
            val apiaryOf = perApiary.flatMapIndexed { index, count -> List(count) { index } }
            val activeHives = apiaryOf.mapIndexed { index, apiaryIndex ->
                val type = when (rnd.nextInt(10)) {
                    in 0..6 -> HiveType.DADANT
                    in 7..8 -> HiveType.ZANDER
                    else -> HiveType.NUCLEUS_BOX
                }
                val input = hiveSample.getOrNull(index) ?: HiveInput(number = "V-2026-%03d".format(index + 1))
                hives.create(input.copy(apiaryId = apiaryList[apiaryIndex].value.meta.id, type = input.type ?: type)) as WriteResult.Saved
            }
            // The hives have stood at their apiaries for over a year (a new hive's stay starts today), so the yield of past batches belongs to them.
            val stays = database.hiveStayDao()
            stays.findLive().forEach { stays.update(it.copy(fromDate = today.minusDays(400))) }
            val colonyInputs = colonySample + List(activeHives.size - colonySample.size) { index ->
                val origin = listOf(ColonyOrigin.SPLIT, ColonyOrigin.SWARM, ColonyOrigin.PURCHASED, null)[rnd.nextInt(4)]
                ColonyInput(name = bulk.colonyNames.getOrNull(index), origin = origin)
            }
            // The colonies have stood in their hives for more than a year, so harvest and inspections of the past belong to their apiaries.
            val created = colonyInputs.mapIndexed { index, colony ->
                colonies.create(colony, Placing(activeHives[index].value.meta.id, today.minusDays(400))) as WriteResult.Saved
            }
            // QN-16: each colony's queen gives the badge; the three hero colonies as before, the others of the last four years.
            val sampleQueens = created.mapIndexed { index, colony ->
                val year = QUEEN_YEARS.getOrNull(index) ?: listOf(2023, 2024, 2024, 2025, 2025, 2025, 2026, 2026)[rnd.nextInt(8)]
                val number = if (index == 0) HERO_QUEEN_NUMBER else if (rnd.nextInt(10) < 3) "B-%02d-%03d".format(year % 100, index) else null
                queens.create(
                    QueenInput(year = year, studbookNumber = number, marked = year == QUEEN_YEARS.first() || index >= QUEEN_YEARS.size && rnd.nextInt(10) < 8),
                    QueenPlacing(colony.value.meta.id, today.minusDays(200)),
                ) as WriteResult.Saved
            }
            val first = created.first().value.meta.id
            // BT-06, BT-09, KO-01: the first queen's colony has an assessment and a needle test, she a Körung result.
            assessments.create(BreedingAssessmentInput(first, today.year, springDevelopment = 6, earlyFlowStrength = 5, winteringIn = 10))
            varroaTests.create(NeedleTestInput(first, today.minusDays(30), 100, 87))
            koerung.create(
                KoerungResultInput(
                    sampleQueens.first().value.meta.id, today.minusDays(60), KoerungKind.FULL, workers = 50, drones = 25,
                    cubitalIndexHundredths = 235, hantelIndexHundredths = 410, discoidalShiftHundredths = -35,
                    counts = mapOf(
                        KoerungCount.HAIR_SHORT to 40, KoerungCount.HAIR_MEDIUM to 10, KoerungCount.FELT_BROAD to 30, KoerungCount.FELT_EQUAL to 20,
                        KoerungCount.WORKER_MARK_OE to 42, KoerungCount.WORKER_MARK_E to 8, KoerungCount.COLOUR_GREY to 50,
                    ),
                ),
            )
            listOf(380L, 40L).forEach {
                inspections.create(InspectionInput(first, today.minusDays(it), strength = 3, broodFrames = 4, foodStores = 2, personId = hans.meta.id))
            }
            inspections.create(
                InspectionInput(first, today.minusDays(12), strength = 3, broodFrames = 5, queenSeen = false, foodStores = 2, personId = maria.meta.id),
            )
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
                    personId = hans.meta.id,
                ),
            )
            treatments.create(TreatmentInput(first, today.minusDays(3), product = care.product, dose = care.dose, withdrawalDays = 14))
            tasks.create(TaskInput(created[1].value.meta.id, today.plusDays(2), care.colonyTask))
            tasks.create(TaskInput(dueDate = today.plusDays(9), title = care.generalTask, personId = maria.meta.id))
            // TP-01, TP-10: templates, two of them quick actions.
            templates.create(
                TemplateInput(care.treatmentTemplate, quickAction = true, content = TreatmentTemplateInput(care.product, care.dose, lengthDays = 1, withdrawalDays = 14)),
            )
            templates.create(
                TemplateInput(care.inspectionTemplate, quickAction = true, content = InspectionTemplateInput(strength = 4, eggsSeen = true, queenSeen = true)),
            )
            templates.create(TemplateInput(care.colonyTask, content = TaskTemplateInput(care.colonyTask, dueInDays = 7)))
            // HV-26: the batch is in a container.
            val bucket = (containers.create(HarvestContainerInput(care.container)) as WriteResult.Saved).value
            val batch = (harvest.createBatch(HarvestBatchInput(BATCH_CODE, today.minusDays(20), honeyType = care.honeyType, containerId = bucket.meta.id)) as WriteResult.Saved).value
            // HV-12, HV-22: an extraction of the batch, and two removals that wait for theirs.
            extractions.record(HarvestExtractionInput(batch.meta.id, today.minusDays(19), maria.meta.id, "21,5"), emptySet())
            removals.create(HarvestRemovalInput(created[0].value.meta.id, today.minusDays(1), "6", honeyType = care.honeyType, personId = maria.meta.id), Grams(2_250))
            removals.create(HarvestRemovalInput(created[1].value.meta.id, today.minusDays(1), amountKg = "11,5", honeyType = care.honeyType, personId = maria.meta.id), null)
            harvest.createEntry(HarvestEntryInput(batch.meta.id, first, "18,4"))
            harvest.createEntry(HarvestEntryInput(batch.meta.id, created[1].value.meta.id, "12,75"))
            harvest.createEntry(HarvestEntryInput(batch.meta.id, amountKg = "6,2"))
            // The rest of the operation: inspections of about three quarters of the colonies (some overdue, some done today), treatments,
            // more tasks, two more batches and removals that wait for their extraction.
            created.drop(QUEEN_YEARS.size).forEachIndexed { offset, colony ->
                val id = colony.value.meta.id
                run {
                    val last = if (offset < 6) 0 else 1 + rnd.nextInt(20)
                    val strength = 2 + rnd.nextInt(4)
                    inspections.create(
                        InspectionInput(id, today.minusDays(last.toLong()), strength, 3 + rnd.nextInt(6), queenSeen = rnd.nextBoolean(), foodStores = 2 + rnd.nextInt(3), personId = team[rnd.nextInt(team.size)].meta.id),
                    )
                    if (rnd.nextBoolean()) {
                        inspections.create(InspectionInput(id, today.minusDays(last + 12L + rnd.nextInt(8)), strength.coerceAtMost(4), 3 + rnd.nextInt(5), foodStores = 3, personId = team[rnd.nextInt(team.size)].meta.id))
                    }
                }
                if (rnd.nextInt(10) < 4) {
                    treatments.create(TreatmentInput(id, today.minusDays(3L + rnd.nextInt(50)), product = care.product, dose = care.dose, withdrawalDays = if (rnd.nextInt(3) == 0) 14 else 0))
                }
            }
            listOf(1, 2).forEach {
                inspections.create(InspectionInput(created[it].value.meta.id, today.minusDays(5L * it), strength = 3 + it % 2, broodFrames = 4 + it, queenSeen = true, foodStores = 3, personId = team[it].meta.id))
            }
            // CF-12: three splits of this year, made by the formation form like the app does it.
            listOf("05-12", "06-03", "06-21").forEachIndexed { index, day ->
                val hive = HiveInput(number = "V-2026-%03d".format(101 + index), apiaryId = home.value.meta.id, type = HiveType.NUCLEUS_BOX)
                val formed = formations.form(
                    ColonyFormationRequest(
                        ColonyFormationInput(FormationKind.BROOD_SPLIT, LocalDate.parse("${today.year}-$day"), created[3 + index * 5].value.meta.id, broodFrames = 3, foodFrames = 2),
                        hive = FormationHive.New(hive),
                    ),
                ) as WriteResult.Saved
                inspections.create(InspectionInput(formed.value.colony.meta.id, today.minusDays(3L + index), strength = 2 + index % 2, broodFrames = 3, queenSeen = true, foodStores = 3, personId = team[index].meta.id))
            }
            bulk.taskTitles.forEachIndexed { index, title ->
                val colony = created[3 + index * 7].value.meta.id
                val apiary = apiaryList[index % apiaryList.size].value.meta.id
                if (index % 3 == 2) {
                    tasks.create(TaskInput(dueDate = today.plusDays(1L + index * 2), title = title, apiaryId = apiary, personId = team[index % team.size].meta.id))
                } else {
                    tasks.create(TaskInput(colony, today.plusDays(index - 1L), title, personId = team[index % team.size].meta.id))
                }
            }
            // HV-26, HV-22: the spring and the summer batch, each in a bucket of its own, with entries of many colonies.
            val buckets = listOf(2, 3).map { (containers.create(HarvestContainerInput(care.container.dropLast(1) + it)) as WriteResult.Saved).value }
            listOf(Triple("2026-07-A", 110L, bulk.honeyTypes[0]), Triple("2026-05-A", 170L, bulk.honeyTypes[1])).forEachIndexed { number, (code, ago, type) ->
                val older = (harvest.createBatch(HarvestBatchInput(code, today.minusDays(ago), honeyType = type, containerId = buckets[number].meta.id)) as WriteResult.Saved).value
                extractions.record(HarvestExtractionInput(older.meta.id, today.minusDays(ago - 1), maria.meta.id, "${20 + number},${5 * number + 4}"), emptySet())
                created.filterIndexed { index, _ -> index % (number + 2) != 1 }.take(45 - 10 * number).forEach { colony ->
                    harvest.createEntry(HarvestEntryInput(older.meta.id, colony.value.meta.id, "${8 + rnd.nextInt(14)},${rnd.nextInt(10)}"))
                }
            }
            created.drop(3).take(36).forEach { colony ->
                harvest.createEntry(HarvestEntryInput(batch.meta.id, colony.value.meta.id, "${9 + rnd.nextInt(14)},${rnd.nextInt(10)}"))
            }
            created.drop(3).take(14).forEachIndexed { offset, colony ->
                removals.create(HarvestRemovalInput(colony.value.meta.id, today.minusDays(1L + offset % 2), "${5 + rnd.nextInt(5)}", honeyType = care.honeyType, personId = team[offset % team.size].meta.id), Grams(2_250))
            }
            // TT-01, VL-02: some hours and a trip of this month, for the business screens.
            val month = today.withDayOfMonth(1)
            timeEntries.create(hans.meta.id, TimeEntryInput(month, 150, ActivityType.INSPECTION, apiaryId = home.value.meta.id))
            timeEntries.create(hans.meta.id, TimeEntryInput(month, 90, ActivityType.HARVEST, notes = care.purpose))
            val days = today.dayOfMonth - 1
            listOf(ActivityType.INSPECTION, ActivityType.TREATMENT, ActivityType.FEEDING, ActivityType.APIARY_WORK, ActivityType.HARVEST, ActivityType.HONEY_PROCESSING, ActivityType.ADMINISTRATION)
                .forEachIndexed { index, activity ->
                    timeEntries.create(team[index % team.size].meta.id.takeIf { index % 2 == 0 } ?: hans.meta.id, TimeEntryInput(month.plusDays(minOf(index * 2 + 1, days).toLong()), 120 + index * 45, activity, apiaryId = apiaryList[index % apiaryList.size].value.meta.id))
                }
            val pickup = (vehicles.create(VehicleInput("Pickup", "BZ 123 AB")) as WriteResult.Saved).value
            trips.create(hans.meta.id, TripInput(month, pickup.meta.id, startKm = 48200, endKm = 48231, fromApiaryId = home.value.meta.id, toText = care.destination, purpose = care.purpose))
            var odometer = 48231
            bulk.trips.forEachIndexed { index, destination ->
                val distance = 14 + rnd.nextInt(60)
                trips.create(hans.meta.id, TripInput(month.plusDays(minOf(index * 3 + 2, days).toLong()), pickup.meta.id, startKm = odometer, endKm = odometer + distance, fromApiaryId = home.value.meta.id, toText = destination, purpose = care.purpose))
                odometer += distance
            }
            // TT-08: the notice is read, so the screenshot shows the hours.
            settings.setTimeNoticeSeen()
        }
        val first = sample.first().name!!

        clickTab(R.string.app_nav_more)
        capture(locale, "1-more")

        // LO-04, LO-15: the area Apiaries shows the apiary overview.
        clickView(R.string.app_nav_apiaries)
        composeRule.waitForText(first)
        capture(locale, "2-apiaries")

        // LO-04: an apiary opens its colonies; editing the apiary is reached from there.
        composeRule.onNode(hasText(first)).performClick()
        composeRule.waitForText(colonySample.first().name!!)
        clickInMenu(HivesR.string.hives_apiary_edit)
        composeRule.waitForText(sample.first().locationText!!)
        capture(locale, "3-apiary-edit")

        // LO-17: the hives are listed under More.
        val firstHive = hiveSample.first()
        clickTab(R.string.app_nav_more)
        clickTab(R.string.app_nav_more)
        clickText(R.string.app_more_hives)
        composeRule.waitForText(firstHive.number)
        capture(locale, "4-hives")

        composeRule.onNode(hasText(firstHive.name!!, substring = true)).performClick()
        composeRule.waitForText(first)
        capture(locale, "5-hive-detail")

        // LO-14: the area Colonies lists all colonies.
        val firstColony = colonySample.first().name!!
        clickView(R.string.app_nav_colonies)
        clickView(R.string.app_nav_colonies)
        composeRule.waitForText(firstColony)
        capture(locale, "6-colonies")

        composeRule.onNode(hasText(firstColony)).performClick()
        composeRule.waitForText(colonySample.first().originNotes!!)
        // HM-44, HM-45: the parts of other features load on their own; the shot waits for the actions and "Recent".
        composeRule.waitForText(composeRule.activity.getString(HarvestR.string.harvest_colony_action_removal))
        composeRule.waitForText(composeRule.activity.getString(InspectionsR.string.inspections_next_due))
        composeRule.waitForText(composeRule.activity.getString(HivesR.string.hives_colony_recent))
        composeRule.waitForIdle()
        capture(locale, "7-colony-detail")

        // HM-42: "Show all" opens the colony history, grouped by year; an inspection opens from there.
        // The sections of the colony load on their own; the button shows once the inspections are there.
        val showAll = hasText(composeRule.activity.getString(UiR.string.core_ui_show_all))
        composeRule.waitFor(showAll)
        composeRule.onAllNodes(showAll).onFirst().performScrollTo().performClick()
        composeRule.waitForText(composeRule.activity.getString(HivesR.string.hives_colony_full_history))
        capture(locale, "18-colony-history")

        val latest = composeRule.activity.getString(InspectionsR.string.inspections_summary_strength, 4)
        composeRule.waitForText(latest)
        composeRule.onNode(hasText(latest, substring = true), useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForText(inspectionNotes)
        capture(locale, "8-inspection-edit")

        clickTab(R.string.app_nav_due)
        // Many items are due; the list starts with the overdue ones.
        composeRule.waitForText(composeRule.activity.getString(RemindersR.string.reminders_due_overdue, "").trim())
        capture(locale, "9-due")

        // Tapping the active area again returns to its start screen.
        clickView(R.string.app_nav_colonies)
        clickView(R.string.app_nav_colonies)
        composeRule.waitForText(firstColony)
        composeRule.onNode(hasText(firstColony)).performClick()
        composeRule.waitForText(care.product)
        // On the large tablets the list is still rebuilt from the database at this moment and swallows a tap now and then (#155).
        clickUntilShown(care.dose) { composeRule.onNode(hasText(care.product), useUnmergedTree = true).performScrollTo().performClick() }
        capture(locale, "10-treatment-edit")

        // The More tab still shows the apiary from above; tapping it again returns to its menu.
        clickTab(R.string.app_nav_more)
        clickTab(R.string.app_nav_more)
        clickText(R.string.app_more_harvest)
        composeRule.waitForText(BATCH_CODE)
        composeRule.onNode(hasText(BATCH_CODE)).performClick()
        composeRule.waitForText(care.honeyType)
        // This section is inserted when its records have loaded.
        composeRule.waitForText(composeRule.activity.getString(HarvestR.string.harvest_extractions))
        capture(locale, "11-harvest-batch")

        // The More tab still shows the batch from above; tapping it again returns to its menu, which leads to the hives.
        clickTab(R.string.app_nav_more)
        clickTab(R.string.app_nav_more)
        clickText(R.string.app_more_hives)
        composeRule.waitFor(hasContentDescription(composeRule.activity.getString(HivesR.string.hives_labels_in_advance))).performClick()
        // The preview is prepared in the background (QR-35).
        composeRule.waitFor(hasContentDescription(composeRule.activity.getString(LabelsR.string.labels_page_preview, 1)))
        capture(locale, "12-labels-in-advance")

        // The More tab still shows the batch from above; tapping it again returns to its menu.
        clickTab(R.string.app_nav_more)
        clickTab(R.string.app_nav_more)
        clickText(R.string.app_more_sync)
        composeRule.waitForText(composeRule.activity.getString(SyncR.string.sync_choose_folder))
        capture(locale, "13-sync")

        // AB-02: "About" is reached from the More menu.
        clickTab(R.string.app_nav_more)
        clickText(R.string.app_more_about)
        composeRule.waitForText(composeRule.activity.getString(AboutR.string.about_privacy_title))
        capture(locale, "14-about")

        // WA-01: the people of the operation, reached from the More menu.
        clickTab(R.string.app_nav_more)
        clickTab(R.string.app_nav_more)
        clickText(R.string.app_more_people)
        composeRule.waitForText("Maria")
        capture(locale, "15-people")

        // WA-06, WA-07: the colonies of an apiary with what was inspected today and the filter for the open ones.
        clickView(R.string.app_nav_apiaries)
        clickView(R.string.app_nav_apiaries)
        composeRule.waitForText(first)
        composeRule.onNode(hasText(first)).performClick()
        composeRule.waitForText(composeRule.activity.getString(HivesR.string.hives_filter_open_today))
        capture(locale, "16-today")

        // WA-12: migrating the hives of an apiary, started from its colony list.
        clickView(R.string.app_nav_apiaries)
        clickView(R.string.app_nav_apiaries)
        composeRule.waitForText(first)
        composeRule.onNode(hasText(first)).performClick()
        clickInMenu(HivesR.string.hives_migrate)
        composeRule.waitForText(composeRule.activity.getString(HivesR.string.hives_migrate_target))
        capture(locale, "17-migrate")

        // TP-01: the templates, reached from the More menu.
        clickTab(R.string.app_nav_more)
        clickTab(R.string.app_nav_more)
        clickText(R.string.app_more_templates)
        composeRule.waitForText(care.treatmentTemplate)
        capture(locale, "19-templates")

        // HV-15, HV-21: the honey harvest with the removals waiting for their extraction, and the list of them.
        clickTab(R.string.app_nav_more)
        clickTab(R.string.app_nav_more)
        clickText(R.string.app_more_harvest)
        composeRule.waitForText(composeRule.activity.getString(HarvestR.string.harvest_not_extracted))
        capture(locale, "20-honey-harvest")
        composeRule.onNode(hasText(composeRule.activity.getString(HarvestR.string.harvest_not_extracted))).performClick()
        composeRule.waitForText(care.honeyType)
        capture(locale, "21-not-extracted")

        // HT-11: every hive type can be edited in the settings.
        clickTab(R.string.app_nav_more)
        clickTab(R.string.app_nav_more)
        clickText(R.string.app_more_settings)
        composeRule.waitFor(hasText(composeRule.activity.getString(SettingsR.string.settings_hive_types)) and hasClickAction()).performScrollTo().performClick()
        composeRule.waitForText("Dadant")
        capture(locale, "22-hive-types")

        // BU-01, TT-04, VL-06: the business area with its two modules, the hours of the month and the trips of the year.
        clickTab(R.string.app_nav_business)
        composeRule.waitForText(composeRule.activity.getString(R.string.app_business_time))
        capture(locale, "23-business")
        // The start page of Business fills asynchronously; a tap before its modules are shown finds nothing on a slow runner.
        clickShown(R.string.app_business_time)
        composeRule.waitForText(composeRule.activity.getString(TimeR.string.time_by_activity))
        capture(locale, "24-time")
        clickTab(R.string.app_nav_business)
        clickTab(R.string.app_nav_business)
        // The start page of Business fills asynchronously; a tap before its modules are shown finds nothing on a slow runner.
        clickShown(R.string.app_business_logbook)
        composeRule.waitForText(composeRule.activity.getString(LogbookR.string.logbook_disclaimer))
        capture(locale, "25-logbook")

        // EV-01, EV-02: the evaluations of the year with the yield of the tour's harvest.
        clickTab(R.string.app_nav_business)
        clickTab(R.string.app_nav_business)
        // The start page of Business fills asynchronously; a tap before its modules are shown finds nothing on a slow runner.
        clickShown(R.string.app_business_evaluations)
        composeRule.waitForText(composeRule.activity.getString(EvaluationsR.string.evaluations_yield))
        capture(locale, "27-evaluations")

        // QN-08, BT-06, KO-06: the page of the first queen with her Körung result, the assessment and the traits of her colony.
        clickView(R.string.app_nav_colonies)
        clickView(R.string.app_nav_colonies)
        // CF-01: the queens are a module of the area Breeding.
        clickTab(R.string.app_nav_breeding)
        // The numbers of the entries load after the page: all queens of the operation and the entries below them.
        composeRule.waitForText(OPERATION_COLONIES.toString())
        composeRule.waitForText(composeRule.activity.getString(R.string.app_breeding_stations))
        capture(locale, "29-breeding")
        clickShown(R.string.app_breeding_queens)
        // 100 queens: scroll to the one with the Körung result.
        composeRule.waitFor(hasScrollAction()).performScrollToNode(hasText(HERO_QUEEN_NUMBER, substring = true))
        composeRule.onAllNodes(hasText(HERO_QUEEN_NUMBER, substring = true), useUnmergedTree = true)[0].performClick()
        composeRule.waitForText(composeRule.activity.getString(QueensR.string.queens_koerung))
        // The button below the results brings the results into view with their heading.
        composeRule.onNode(hasText(composeRule.activity.getString(QueensR.string.queens_koerung_add))).performScrollTo()
        composeRule.waitForIdle()
        capture(locale, "28-queen-koerung")

        // AC-03, AC-07: the contact of an apiary opens from its page, with call, copy and its apiaries.
        clickView(R.string.app_nav_apiaries)
        clickView(R.string.app_nav_apiaries)
        composeRule.waitForText(first)
        composeRule.onNode(hasText(first)).performClick()
        composeRule.waitForText(CONTACT_NAME)
        composeRule.onNode(hasText(CONTACT_NAME), useUnmergedTree = true).performClick()
        composeRule.waitForText(care.contactNotes)
        capture(locale, "26-contact")
    }

    /** Taps, and taps again when [text] does not show within a few seconds, because a tap during a rebuild of the screen is lost. */
    @OptIn(ExperimentalTestApi::class)
    private fun clickUntilShown(text: String, click: () -> Unit) {
        repeat(CLICK_ATTEMPTS) {
            click()
            try {
                composeRule.waitUntilAtLeastOneExists(hasText(text, substring = true), timeoutMillis = CLICK_WAIT_MILLIS)
                return
            } catch (_: ComposeTimeoutException) {
                // tap again
            }
        }
        composeRule.waitForText(text)
    }

    /** LO-05: a view of the switch of Bees, reached from the start screen of Bees whatever was open before. */
    private fun clickView(resId: Int) {
        clickTab(R.string.app_nav_bees)
        clickTab(R.string.app_nav_bees)
        composeRule.onNode(hasText(composeRule.activity.getString(resId)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).tapWithoutRipple()
        composeRule.waitForIdle()
    }

    /** A click without the touch: the ripple of a tap stays on the bar and runs on the real time, so it differs between recordings. */
    private fun SemanticsNodeInteraction.tapWithoutRipple() {
        performSemanticsAction(SemanticsActions.OnClick)
    }

    /** A tap on an area of the bottom bar; its label may also be a screen's title. */
    private fun clickTab(resId: Int) {
        composeRule.onNode(hasText(composeRule.activity.getString(resId)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).tapWithoutRipple()
        composeRule.waitForIdle()
    }

    /** LF-17: an action of the apiary is in the menu of the top bar. */
    private fun clickInMenu(resId: Int) {
        composeRule.onNode(hasContentDescription(composeRule.activity.getString(UiR.string.core_ui_more_actions))).performClick()
        clickShown(resId)
    }

    /** Waits until the entry is shown, then taps its text; list entries merge their text into the row. */
    private fun clickShown(resId: Int) {
        val text = composeRule.activity.getString(resId)
        composeRule.waitForText(text)
        composeRule.onNode(hasText(text), useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
    }

    private fun clickText(resId: Int) {
        composeRule.onNode(hasText(composeRule.activity.getString(resId))).performClick()
        composeRule.waitForIdle()
    }

    private fun capture(locale: String, name: String) {
        val only = onlyShots
        if (only != null) {
            if (name !in only) return
            pending.add(name)
        }
        // A ripple or a transition still running would look different in every recording (ADR 0114).
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        composeRule.waitForIdle()
        val file = File(screenshotDir, "$locale/$device/$name.png").also { it.parentFile?.mkdirs() }
        composeRule.onRoot().captureRoboImage(file.path)
        if (only != null && pending.containsAll(only)) throw TourDone()
    }

    private companion object {
        val PEOPLE = listOf("Hans", "Maria")

        /** The queen years of the three sample colonies, the first one marked. */
        val QUEEN_YEARS = listOf(2025, 2026, 2024)
        const val HERO_QUEEN_NUMBER = "H-25-001"
        const val OPERATION_SEED = 20261119
        const val RELEASE_APP_NAME = "HiveDirector"
        const val BATCH_CODE = "2026-10-A"

        /** The day of every recording (ADR 0114), some weeks after the newest batch of the sample. */
        val SCREENSHOT_DAY: LocalDate = LocalDate.of(2026, 10, 28)

        /** The first half of every ID of a recording: a version 4 UUID whose second half counts up. */
        const val SCREENSHOT_ID_BITS = 0x4844000000004000L
        const val CONTACT_NAME = "Anna Huber"
        /** The colonies of the sample operation, each with its queen. */
        const val OPERATION_COLONIES = 100
        const val SETTLE_MILLIS = 2_000L
        const val CLICK_ATTEMPTS = 4
        const val CLICK_WAIT_MILLIS = 8_000L

        // The screens of the store listing; set by app/build.gradle.kts, which also copies them for the store.
        val STORE_SHOTS = System.getProperty("hivedirector.storeScreenshots").orEmpty().split(",").filter { it.isNotEmpty() }.toSet()

        // Set by app/build.gradle.kts; points to docs/screenshots/.
        val screenshotDir = File(System.getProperty("hivedirector.screenshotDir") ?: "build/screenshots")
    }
}
