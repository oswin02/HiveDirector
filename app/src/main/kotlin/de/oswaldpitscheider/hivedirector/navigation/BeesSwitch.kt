package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.R

/** LO-05: the switch "Colonies | Apiaries" at the top of the start screens of the area Bees. */
@Composable
internal fun BeesSwitch(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) =
    AreaSwitch(NavArea.BEES, selected, onSelect) { if (it == TopLevelDestination.COLONIES) R.string.app_nav_colonies else R.string.app_nav_apiaries }

/** CA-06: the switch "Overview | Calendar" at the top of the start screens of the area Due. */
@Composable
internal fun DueViewSwitch(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) =
    AreaSwitch(NavArea.DUE, selected, onSelect) { if (it == TopLevelDestination.DUE) R.string.app_nav_overview else R.string.app_nav_calendar }

/** The views of [area] as connected buttons; each keeps its own history (LO-15, CA-06). */
@Composable
private fun AreaSwitch(area: NavArea, selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit, label: (TopLevelDestination) -> Int) {
    val views = area.views
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        views.forEachIndexed { index, view ->
            SegmentedButton(
                selected = view == selected,
                onClick = { onSelect(view) },
                shape = SegmentedButtonDefaults.itemShape(index, views.size),
            ) {
                Text(stringResource(label(view)))
            }
        }
    }
}
