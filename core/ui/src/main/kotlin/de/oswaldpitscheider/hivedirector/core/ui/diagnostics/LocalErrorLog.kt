package de.oswaldpitscheider.hivedirector.core.ui.diagnostics

import androidx.compose.runtime.staticCompositionLocalOf
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog

/** The error log for what a screen catches itself, such as a file no app can open (ER-01); set by the activity, null in tests. */
val LocalErrorLog = staticCompositionLocalOf<ErrorLog?> { null }
