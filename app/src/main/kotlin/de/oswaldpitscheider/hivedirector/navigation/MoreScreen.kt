package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.R

/** Start screen of the More tab. Sync and about join with their milestones. */
@Composable
internal fun MoreScreen(onApiaries: () -> Unit, onHarvest: () -> Unit, onSettings: () -> Unit) {
    Column {
        ListItem(
            headlineContent = { Text(stringResource(R.string.more_apiaries)) },
            modifier = Modifier.clickable(onClick = onApiaries),
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text(stringResource(R.string.more_harvest)) },
            modifier = Modifier.clickable(onClick = onHarvest),
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text(stringResource(R.string.more_settings)) },
            modifier = Modifier.clickable(onClick = onSettings),
        )
        HorizontalDivider()
    }
}
