package de.oswaldpitscheider.hivedirector.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The snackbar host of the screen's [ReadableScaffold], so a part of a screen that belongs to another feature can show
 * a message with an action, e.g. "Undo" (TP-11). Null outside such a screen.
 */
val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState?> { null }

/**
 * How much room at the bottom of the screen something above it takes, e.g. the app's floating scan button. Messages
 * appear above it (LS-02).
 */
val LocalSnackbarBottomInset = compositionLocalOf { 0.dp }

/** LS-03, LS-04: the widest content of a screen, so lines and forms stay readable on tablets and Chromebooks. */
object ContentWidth {
    /** Lists, forms, detail pages, the settings and "About". */
    val READABLE: Dp = 640.dp

    /** The preview of the label page, so the labels keep their proportions. */
    val LABEL_PAGE: Dp = 840.dp
}

/**
 * A screen with its top bar across the full width and its content at most [maxContentWidth] wide, centred in the
 * space next to the navigation (LS-03, LS-04). In a compact window the content fills the width as before.
 *
 * The content ends above the open keyboard, so fields and buttons at the bottom stay reachable (LF-10). The app draws
 * edge to edge, so Android does not resize the window for the keyboard.
 */
@Composable
fun ReadableScaffold(
    topBar: @Composable () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    snackbarHost: @Composable () -> Unit = { SnackbarHost(snackbarHostState) },
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.background,
    maxContentWidth: Dp = ContentWidth.READABLE,
    content: @Composable (PaddingValues) -> Unit,
) = Scaffold(
    topBar = topBar,
    snackbarHost = { Box(Modifier.padding(bottom = LocalSnackbarBottomInset.current)) { snackbarHost() } },
    floatingActionButton = floatingActionButton,
    containerColor = containerColor,
    contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime),
) { padding ->
    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = maxContentWidth).fillMaxWidth()) { content(padding) }
        }
    }
}
