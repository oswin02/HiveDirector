package de.oswaldpitscheider.hivedirector.core.ui.layout

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class ReadableScaffoldTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(maxWidth: androidx.compose.ui.unit.Dp = ContentWidth.READABLE) = composeRule.setContent {
        ReadableScaffold(
            topBar = { Box(Modifier.fillMaxWidth().height(64.dp).testTag("bar")) },
            maxContentWidth = maxWidth,
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxWidth().height(100.dp).testTag("content"))
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `LS-03 in a wide window the content is at most 640 dp wide and centred, the top bar spans the full width`() {
        show()

        val content = composeRule.onNodeWithTag("content").getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithTag("bar").getUnclippedBoundsInRoot()

        assertEquals(640.dp, content.right - content.left)
        assertEquals(180.dp, content.left)
        assertEquals(1000.dp, bar.right - bar.left)
    }

    @Test
    @Config(qualifiers = "w360dp-h720dp")
    fun `LS-03 in a compact window nothing changes`() {
        show()

        val content = composeRule.onNodeWithTag("content").getUnclippedBoundsInRoot()

        assertEquals(0.dp, content.left)
        assertEquals(360.dp, content.right)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `LS-04 the label page preview may use up to 840 dp`() {
        show(ContentWidth.LABEL_PAGE)

        val content = composeRule.onNodeWithTag("content").getUnclippedBoundsInRoot()

        assertEquals(840.dp, content.right - content.left)
    }

    @Test
    @Config(qualifiers = "w360dp-h720dp-mdpi")
    fun `LF-10 the content ends above the open keyboard`() {
        lateinit var view: View
        composeRule.setContent {
            view = LocalView.current
            ReadableScaffold { padding -> Box(Modifier.padding(padding).fillMaxSize().testTag("content")) }
        }

        // mdpi: 1 px is 1 dp. A keyboard 300 dp high.
        composeRule.runOnIdle {
            val keyboard = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 300))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(view, keyboard)
        }

        assertEquals(420.dp, composeRule.onNodeWithTag("content").getUnclippedBoundsInRoot().bottom)
    }

    @Test
    @Config(qualifiers = "w360dp-h720dp")
    fun `TP-11 a part of the screen shows a message with an action through the shared snackbar host`() {
        composeRule.setContent {
            ReadableScaffold { padding ->
                val snackbar = LocalSnackbarHostState.current
                LaunchedEffect(Unit) { snackbar?.showSnackbar("Saved", actionLabel = "Undo") }
                Box(Modifier.padding(padding).fillMaxSize())
            }
        }

        composeRule.onNodeWithText("Saved").assertIsDisplayed()
        composeRule.onNodeWithText("Undo").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h720dp")
    fun `LS-02 a message with an action appears above the space a floating button takes`() {
        composeRule.setContent {
            val host = remember { SnackbarHostState() }
            CompositionLocalProvider(LocalSnackbarBottomInset provides 72.dp) {
                ReadableScaffold(snackbarHostState = host) {}
            }
            LaunchedEffect(host) { host.showSnackbar("Saved", actionLabel = "Undo") }
        }

        val screen = composeRule.onRoot().getUnclippedBoundsInRoot()
        val action = composeRule.onNodeWithText("Undo").getUnclippedBoundsInRoot()

        assertTrue("the action ends at ${action.bottom}", action.bottom <= screen.bottom - 72.dp)
    }
}
