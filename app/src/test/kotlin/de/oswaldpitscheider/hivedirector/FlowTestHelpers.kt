package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule

/** Waits until [text] is shown. Room delivers on its own executor, which the Compose idling does not track. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeTestRule.waitForText(text: String) {
    waitUntilAtLeastOneExists(hasText(text, substring = true), timeoutMillis = 5_000)
}
