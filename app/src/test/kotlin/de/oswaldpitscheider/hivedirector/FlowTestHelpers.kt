package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async

/** Waits until [text] is shown. Room delivers on its own executor, which the Compose idling does not track. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeTestRule.waitForText(text: String) {
    waitUntilAtLeastOneExists(hasText(text, substring = true), timeoutMillis = 5_000)
}

/**
 * Writes test data in the background while the main thread keeps running, so the app started by the test
 * is never stuck behind a blocked main thread. The first test in a test process opens the database and
 * needs several seconds, more on a busy machine.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> ComposeTestRule.seed(block: suspend () -> T): T {
    val result = CoroutineScope(Dispatchers.IO).async { block() }
    waitUntil(timeoutMillis = 60_000) { result.isCompleted }
    return result.getCompleted()
}
