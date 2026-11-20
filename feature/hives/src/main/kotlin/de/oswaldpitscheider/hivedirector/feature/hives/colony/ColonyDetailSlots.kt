package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.compose.runtime.Composable
import java.util.UUID

/**
 * HM-41, HM-44, ADR 0046, ADR 0081: the parts of the colony detail that belong to other features, filled by `:app`:
 * [notices] below the header, [actions] below them, [tasks] above "Recent", and the rarer [sections] below the facts.
 */
class ColonyDetailSlots(
    val notices: @Composable (colonyId: UUID) -> Unit,
    val actions: @Composable (colonyId: UUID) -> Unit,
    val tasks: @Composable (colonyId: UUID) -> Unit,
    val sections: @Composable (colonyId: UUID) -> Unit,
)
