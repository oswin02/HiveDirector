package de.oswaldpitscheider.hivedirector.core.ui.state

/** What a screen shows: every screen handles loading, content and empty. */
sealed interface ScreenState<out T> {
    data object Loading : ScreenState<Nothing>
    data object Empty : ScreenState<Nothing>
    data class Content<out T>(val value: T) : ScreenState<T>
}

fun <T> List<T>.toScreenState(): ScreenState<List<T>> =
    if (isEmpty()) ScreenState.Empty else ScreenState.Content(this)

fun <T : Any> T?.toScreenState(): ScreenState<T> =
    if (this == null) ScreenState.Empty else ScreenState.Content(this)
