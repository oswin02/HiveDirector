package de.oswaldpitscheider.hivedirector

import android.Manifest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.feature.scanner.BarcodeCamera
import de.oswaldpitscheider.hivedirector.feature.scanner.PhotoCamera
import de.oswaldpitscheider.hivedirector.feature.scanner.ScannerModule
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR
import de.oswaldpitscheider.hivedirector.feature.scanner.R as ScannerR

/**
 * MVP flow "record an inspection" via scan: scan hive → colony detail → inspect → fields → save → history shows the
 * new entry (QR-22, IN-08). Robolectric has no camera; a stand-in reports the code of the hive.
 */
@HiltAndroidTest
@UninstallModules(ScannerModule::class)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ScanInspectionFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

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

    @Inject
    lateinit var hives: HiveRepository

    @Inject
    lateinit var colonies: ColonyRepository

    @Inject
    lateinit var settings: SettingsRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        shadowOf(composeRule.activity.application).grantPermissions(Manifest.permission.CAMERA)
        composeRule.seed {
            val hive = (hives.create(HiveInput(number = "V-1")) as WriteResult.Saved<Hive>).value
            colonies.create(ColonyInput(name = "Linde"), Placing(hive.meta.id))
            code = QrCode.encode(hive)
        }
    }

    @Test
    fun `QR-55 the first scan asks for the consent, then the scan works`() {
        composeRule.onNode(hasContentDescription(text(R.string.app_scan_hive))).performClick()

        composeRule.waitForText(text(ScannerR.string.scanner_consent_why))
        composeRule.onNode(hasText(text(ScannerR.string.scanner_consent_agree))).performClick()

        composeRule.waitForText(text(InspectionsR.string.inspections_add))
    }

    @Test
    fun `IN-08 and QR-22 a scanned hive leads to a new inspection of its colony in one tap`() {
        // The beekeeper has agreed to the data of the scanning library before (QR-55).
        composeRule.seed { settings.setScannerConsent(true) }
        composeRule.onNode(hasContentDescription(text(R.string.app_scan_hive))).performClick()

        // One tap after the scan: the inspection of the colony living in the hive.
        composeRule.waitForText(text(InspectionsR.string.inspections_add))
        composeRule.onAllNodes(hasText(text(InspectionsR.string.inspections_add)) and hasClickAction()).onFirst().performClick()

        composeRule.waitForText(text(InspectionsR.string.inspections_strength))
        // The form shows its labels before Room has delivered the colony; wait for the name instead of asserting at once (#282).
        composeRule.waitForText("Linde")
        composeRule.onAllNodes(hasText("3") and hasClickAction()).onFirst().performClick()
        composeRule.onNode(hasText(text(UiR.string.core_ui_save))).performScrollTo().performClick()

        composeRule.waitForText(composeRule.activity.getString(InspectionsR.string.inspections_summary_strength, 3))
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)
}
