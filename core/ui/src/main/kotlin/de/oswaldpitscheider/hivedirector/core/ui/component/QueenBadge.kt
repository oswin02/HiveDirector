package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour

const val QUEEN_BADGE_TAG = "queenBadge"

/** The marking colour as on the queen's plate; fixed colours, independent of the theme (HM-23). */
fun QueenColour.color(): Color = when (this) {
    QueenColour.WHITE -> Color(0xFFFFFFFF)
    QueenColour.YELLOW -> Color(0xFFFFD600)
    QueenColour.RED -> Color(0xFFD50000)
    QueenColour.GREEN -> Color(0xFF00A651)
    QueenColour.BLUE -> Color(0xFF1565C0)
}

/** Text on the marking colour: dark on white and yellow, white on the others. */
private fun QueenColour.onColor(): Color = when (this) {
    QueenColour.WHITE, QueenColour.YELLOW -> Color(0xFF1F1B13)
    else -> Color.White
}

/**
 * LF-03: the queen as a circle filled in her marking colour with the last two digits of [queenYear];
 * without a year an empty outlined circle. Outlined, so white shows on light backgrounds.
 */
@Composable
fun QueenBadge(queenYear: Int?, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val colour = QueenColour.forYear(queenYear)
    Box(
        modifier
            .testTag(QUEEN_BADGE_TAG)
            .size(size)
            .background(colour?.color() ?: Color.Transparent, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (colour != null && queenYear != null) {
            Text(
                "%02d".format(queenYear % 100),
                color = colour.onColor(),
                style = if (size >= 48.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
