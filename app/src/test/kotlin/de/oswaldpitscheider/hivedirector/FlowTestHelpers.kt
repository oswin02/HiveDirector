package de.oswaldpitscheider.hivedirector

import android.os.Looper
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import org.robolectric.Shadows.shadowOf

/** Waits until [text] is shown. Room delivers on its own executor, which the Compose idling does not track. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeTestRule.waitForText(text: String) {
    waitFor(hasText(text, substring = true))
}

/** Waits until a node matching [matcher] is shown, for the same reason as [waitForText], and returns it. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeTestRule.waitFor(matcher: SemanticsMatcher): SemanticsNodeInteraction {
    waitUntilAtLeastOneExists(matcher, timeoutMillis = WAIT_TIMEOUT_MILLIS)
    return onNode(matcher)
}

/**
 * Writes test data in the background and runs the main thread's queue meanwhile. The app started by the test
 * reads the device settings on the main thread; the seeding needs them too (the device ID of every record) and
 * waits until that read is done, which only happens while the main thread's queue runs (#79).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> ComposeTestRule.seed(block: suspend () -> T): T {
    val result = CoroutineScope(Dispatchers.IO).async { block() }
    val deadline = System.nanoTime() + SEED_TIMEOUT_NANOS
    while (!result.isCompleted) {
        if (System.nanoTime() > deadline) {
            Thread.getAllStackTraces().forEach { (thread, frames) ->
                System.err.println("THREAD ${thread.name} ${thread.state}")
                frames.take(20).forEach { System.err.println("    at $it") }
            }
            error("Seeding the test data did not finish within 60 s; the threads are listed above.")
        }
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(5)
    }
    waitForIdle()
    return result.getCompleted()
}

/** How long a test waits for a screen to show what the database delivers; generous, because a loaded machine makes it slow. */
private const val WAIT_TIMEOUT_MILLIS = 15_000L

private const val SEED_TIMEOUT_NANOS = 60_000_000_000L
