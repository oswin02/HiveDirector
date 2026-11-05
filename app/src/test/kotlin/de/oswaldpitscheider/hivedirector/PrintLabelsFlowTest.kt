package de.oswaldpitscheider.hivedirector

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.feature.labels.LabelContent
import de.oswaldpitscheider.hivedirector.feature.labels.LabelPdfWriter
import de.oswaldpitscheider.hivedirector.feature.labels.LabelsModule
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR
import de.oswaldpitscheider.hivedirector.feature.labels.R as LabelsR

/** MVP flow "print labels": Hives tab → select hives → export labels → PDF shared (QR-10, QR-13, QR-16). */
@HiltAndroidTest
@UninstallModules(LabelsModule::class)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class PrintLabelsFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val written = mutableListOf<List<LabelContent>>()

    /** Robolectric cannot create PDFs; the label page drawing is tested in `:feature:labels`. */
    @BindValue
    @JvmField
    val writer = LabelPdfWriter { _, labels, out ->
        written += labels
        out.write("%PDF-1.4".toByteArray())
        1
    }

    @Inject
    lateinit var hives: HiveRepository

    private lateinit var blue: Hive

    @Before
    fun setUp() {
        hiltRule.inject()
        blue = composeRule.seed { (hives.create(HiveInput(number = "V-1", name = "Big blue")) as WriteResult.Saved<Hive>).value }
    }

    @Test
    fun `QR-10 QR-13 and QR-16 selected hives are shared as a label PDF`() {
        // LO-17: the hives are listed under More.
        composeRule.waitFor(hasText(text(R.string.nav_more)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
        composeRule.waitFor(hasText(text(R.string.more_hives))).performClick()
        composeRule.waitForText("Big blue")
        composeRule.onNode(hasText("Big blue", substring = true)).performTouchInput { longClick() }
        composeRule.onAllNodes(hasText(text(HivesR.string.hives_print_labels))).onFirst().performClick()

        // QR-35: sharing waits until the preview is prepared in the background.
        composeRule.waitFor(hasText(text(LabelsR.string.labels_share)) and isEnabled()).performScrollTo().performClick()
        // The PDF is written off the main thread; the share sheet opens afterwards.
        val activity = shadowOf(composeRule.activity)
        composeRule.waitUntil(timeoutMillis = 5_000) { activity.peekNextStartedActivity() != null }

        assertEquals(listOf(listOf(LabelContent(QrCode.encode(blue), "Big blue", number = blue.number.value))), written)
        val chooser = activity.nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("application/pdf", send.type)
        assertEquals("content", send.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)!!.scheme)
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)
}
