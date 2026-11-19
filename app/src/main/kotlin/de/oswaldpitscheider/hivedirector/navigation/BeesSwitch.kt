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
internal fun BeesSwitch(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) {
    val views = NavArea.BEES.views
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        views.forEachIndexed { index, view ->
            SegmentedButton(
                selected = view == selected,
                onClick = { onSelect(view) },
                shape = SegmentedButtonDefaults.itemShape(index, views.size),
            ) {
                Text(stringResource(if (view == TopLevelDestination.COLONIES) R.string.nav_colonies else R.string.nav_apiaries))
            }
        }
    }
}
