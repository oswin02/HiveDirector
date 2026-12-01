package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/** How far a finger has to move sideways so that it counts as a swipe. */
private val SWIPE_DISTANCE = 56.dp

/**
 * CA-19: a swipe to the left calls [onNext], one to the right [onPrevious], once the finger is lifted. What scrolls
 * vertically inside keeps scrolling; with [enabled] false nothing reacts.
 */
@Composable
fun Modifier.horizontalSwipe(onPrevious: () -> Unit, onNext: () -> Unit, enabled: Boolean = true): Modifier {
    val previous by rememberUpdatedState(onPrevious)
    val next by rememberUpdatedState(onNext)
    if (!enabled) return this
    return pointerInput(Unit) {
        var moved = 0f
        detectHorizontalDragGestures(
            onDragStart = { moved = 0f },
            onDragEnd = {
                val needed = SWIPE_DISTANCE.toPx()
                if (moved <= -needed) next() else if (moved >= needed) previous()
            },
        ) { change, amount ->
            change.consume()
            moved += amount
        }
    }
}
