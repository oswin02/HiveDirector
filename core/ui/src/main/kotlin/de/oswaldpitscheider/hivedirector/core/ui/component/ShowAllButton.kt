package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.R

/** HM-41, HM-43, WA-16: ends a list that leaves out older entries. */
@Composable
fun ShowAllButton(onClick: () -> Unit, modifier: Modifier = Modifier, label: String = stringResource(R.string.core_ui_show_all)) {
    TextButton(onClick = onClick, modifier = modifier) { Text(label) }
}
