package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// CA-19: a swipe sideways changes the month, over a list that scrolls and over rows that can be tapped.
@RunWith(AndroidJUnit4::class)
class HorizontalSwipeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(enabled: Boolean = true) = composeRule.setContent {
        LazyColumn(Modifier.fillMaxSize().horizontalSwipe({ calls += "previous" }, { calls += "next" }, enabled)) {
            items(40) { Text("Row $it", Modifier.height(48.dp).clickable { calls += "tap" }) }
        }
    }

    private fun gesture(block: androidx.compose.ui.test.TouchInjectionScope.() -> Unit) {
        composeRule.onRoot().performTouchInput(block)
        composeRule.waitForIdle()
    }

    @Test
    fun `CA-19 a swipe to the left goes to the next and one to the right to the previous, and taps nothing`() {
        show()

        gesture { swipeLeft() }
        gesture { swipeRight() }

        assertEquals(listOf("next", "previous"), calls)
    }

    @Test
    fun `CA-19 a short or a vertical movement changes nothing`() {
        show()

        gesture { swipeLeft(startX = centerX, endX = centerX - 30.dp.toPx()) }
        gesture { swipeUp() }

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `CA-19 a view that must not swipe does not react`() {
        show(enabled = false)

        gesture { swipeLeft() }

        assertEquals(emptyList<String>(), calls)
    }
}
