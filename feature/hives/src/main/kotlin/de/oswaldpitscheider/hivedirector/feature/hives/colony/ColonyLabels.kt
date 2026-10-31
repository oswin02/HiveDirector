package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.feature.hives.R

@StringRes
internal fun ColonyStatus.label(): Int = when (this) {
    ColonyStatus.ACTIVE -> R.string.hives_status_colony_active
    ColonyStatus.DEAD -> R.string.hives_status_dead
    ColonyStatus.MERGED -> R.string.hives_status_merged
    ColonyStatus.SOLD -> R.string.hives_status_sold
    ColonyStatus.ABSCONDED -> R.string.hives_status_absconded
}

@StringRes
internal fun ColonyOrigin.label(): Int = when (this) {
    ColonyOrigin.SWARM -> R.string.hives_origin_swarm
    ColonyOrigin.SPLIT -> R.string.hives_origin_split
    ColonyOrigin.PURCHASED -> R.string.hives_origin_purchased
    ColonyOrigin.PACKAGE -> R.string.hives_origin_package
    ColonyOrigin.OTHER -> R.string.hives_origin_other
}

@StringRes
internal fun QueenColour.label(): Int = when (this) {
    QueenColour.WHITE -> R.string.hives_queen_white
    QueenColour.YELLOW -> R.string.hives_queen_yellow
    QueenColour.RED -> R.string.hives_queen_red
    QueenColour.GREEN -> R.string.hives_queen_green
    QueenColour.BLUE -> R.string.hives_queen_blue
}

/** The marking colour as on the queen's plate; fixed colours, independent of the theme. */
private fun QueenColour.color(): Color = when (this) {
    QueenColour.WHITE -> Color(0xFFFFFFFF)
    QueenColour.YELLOW -> Color(0xFFFFD600)
    QueenColour.RED -> Color(0xFFD50000)
    QueenColour.GREEN -> Color(0xFF00A651)
    QueenColour.BLUE -> Color(0xFF1565C0)
}

/** HM-23: a dot in the queen's marking colour, outlined so white shows on light backgrounds. */
@Composable
internal fun QueenDot(colour: QueenColour, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(16.dp)
            .background(colour.color(), CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}
