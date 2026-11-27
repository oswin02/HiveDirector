package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarKind

/** CA-08: the colour of the dot and of the mark of an entry of this kind. */
@Composable
fun CalendarKind.colour(): Color {
    val scheme = MaterialTheme.colorScheme
    return when (this) {
        CalendarKind.EVENT -> scheme.primary
        CalendarKind.INSPECTION -> scheme.tertiary
        CalendarKind.WITHDRAWAL -> scheme.error
        CalendarKind.OUT_WINTERING -> scheme.secondary
        CalendarKind.TASK -> scheme.onSurfaceVariant
    }
}
