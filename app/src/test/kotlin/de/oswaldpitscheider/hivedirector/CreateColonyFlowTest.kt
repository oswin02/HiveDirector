package de.oswaldpitscheider.hivedirector

import android.Manifest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import de.oswaldpitscheider.hivedirector.feature.scanner.BarcodeCamera
import de.oswaldpitscheider.hivedirector.feature.scanner.PhotoCamera
import de.oswaldpitscheider.hivedirector.feature.scanner.ScannerModule
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.UUID
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR
import de.oswaldpitscheider.hivedirector.feature.scanner.R as ScannerR

/**
 * MVP flow "create a colony" (screens and navigation): Colonies tab → add → name → optional hive → save → colony
 * detail; and through the scan of a new label (QR-27) or of a hive from the picker (HM-40). Robolectric has no camera;
 * a stand-in reports [code].
 */
@HiltAndroidTest
@UninstallModules(ScannerModule::class)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class CreateColonyFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var hives: HiveRepository

    @Inject
    lateinit var settings: SettingsRepository

    private var code = ""

    @BindValue
    @JvmField
    val camera: BarcodeCamera = object : BarcodeCamera {
        @Composable
        override fun Preview(onCode: (String) -> Unit, torchOn: Boolean, onTorchAvailable: (Boolean) -> Unit, modifier: Modifier) {
            LaunchedEffect(Unit) { onCode(code) }
        }
    }

    /** PH-01: Robolectric has no camera; the photo camera of the app is not used in this flow. */
    @BindValue
    @JvmField
    val photoCamera: PhotoCamera = object : PhotoCamera {
        @Composable
        override fun Preview(takeSignal: Int, outputDir: java.io.File, onSaved: (String) -> Unit, onError: (Throwable) -> Unit, modifier: Modifier) = Unit
    }

    private lateinit var bigBlue: Hive

    @Before
    fun setUp() {
        hiltRule.inject()
        shadowOf(composeRule.activity.application).grantPermissions(Manifest.permission.CAMERA)
        // The beekeeper has agreed to the data of the scanning library before (QR-55).
        composeRule.seed { settings.setScannerConsent(true) }
        composeRule.seed { bigBlue = (hives.create(HiveInput(number = "V-1", name = "Big blue")) as WriteResult.Saved<Hive>).value }
    }

    @Test
    fun `QR-25 and QR-27 scanning a new label sets up the hive with a new colony, which opens`() {
        code = QrCode.encode(HiveNumber("V-007"), UUID.randomUUID())
        composeRule.onNode(hasContentDescription(text(R.string.app_scan_hive))).performClick()

        composeRule.waitForText(composeRule.activity.getString(ScannerR.string.scanner_new_hive_title, "V-007"))
        composeRule.onNode(hasText(text(ScannerR.string.scanner_new_hive_new_colony))).assertIsSelected()
        composeRule.onNode(hasText(text(ScannerR.string.scanner_new_hive_create))).performClick()

        // The colony opens, ready for the inspection, living in the new hive.
        composeRule.waitForText(text(HivesR.string.hives_colony_history))
        // The placement under "Recent" and the fact both name the hive.
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_colony_hive)) and hasText("V-007")).onFirst().assertExists()
    }

    @Test
    fun `HM-40 the hive of a new colony is picked by scanning its label`() {
        code = QrCode.encode(bigBlue)
        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_colony_add))).performClick()

        composeRule.onNode(hasContentDescription(text(HivesR.string.hives_scan_hive))).performClick()

        // Back in the form with the scanned hive chosen.
        composeRule.waitForText("Big blue")
        composeRule.onNode(hasText(text(UiR.string.core_ui_save))).performScrollTo().performClick()
        composeRule.waitForText(text(HivesR.string.hives_colony_history))
        // The placement under "Recent" and the fact both name the hive.
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_colony_hive)) and hasText("Big blue")).onFirst().assertExists()
    }

    @Test
    fun `HM-20 and HM-21 a new colony placed in a hive opens with that hive`() {
        composeRule.waitFor(hasContentDescription(text(HivesR.string.hives_colony_add))).performClick()

        composeRule.onNode(hasSetTextAction() and hasText(text(HivesR.string.hives_colony_name))).performTextInput("Linde")
        composeRule.onNode(hasText(text(HivesR.string.hives_colony_no_hive))).performClick()
        composeRule.waitForText("Big blue")
        composeRule.onNode(hasText("Big blue")).performClick()
        composeRule.onNode(hasText(text(UiR.string.core_ui_save))).performScrollTo().performClick()

        // The detail shows the colony's name in the title and in the header (LF-08), and the hive it lives in.
        composeRule.waitForText(text(HivesR.string.hives_colony_history))
        assertEquals(2, composeRule.onAllNodes(hasText("Linde")).fetchSemanticsNodes().size)
        // The placement under "Recent" and the fact both name the hive.
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_colony_hive)) and hasText("Big blue")).onFirst().assertExists()
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)
}
