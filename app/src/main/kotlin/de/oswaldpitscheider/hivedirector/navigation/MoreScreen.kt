package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.R

/** Start screen of the More tab. */
@Composable
internal fun MoreScreen(
    onApiaries: () -> Unit,
    onHarvest: () -> Unit,
    onSync: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    unreadSyncNotices: Boolean,
) {
    Column {
        Entry(R.string.more_apiaries, onApiaries)
        Entry(R.string.more_harvest, onHarvest)
        // SY-20: a dot while the last sync left notices the user has not seen.
        Entry(R.string.more_sync, onSync, dot = unreadSyncNotices)
        Entry(R.string.more_settings, onSettings)
        Entry(R.string.more_about, onAbout)
    }
}

@Composable
private fun Entry(label: Int, onClick: () -> Unit, dot: Boolean = false) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        trailingContent = if (dot) {
            { Badge() }
        } else {
            null
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}
