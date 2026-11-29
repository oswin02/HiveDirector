package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar

/** Start screen of the area More; the apiaries have an area of their own (LO-05). */
@Composable
internal fun MoreScreen(
    onHives: () -> Unit,
    onHarvest: () -> Unit,
    onRegister: () -> Unit,
    onTemplates: () -> Unit,
    onSync: () -> Unit,
    onPeople: () -> Unit,
    onSettings: () -> Unit,
    onWeather: () -> Unit,
    onManual: () -> Unit,
    onAbout: () -> Unit,
    unreadSyncNotices: Boolean,
) {
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.app_nav_more)) }) { padding ->
        // Scrolls, so every entry stays reachable in landscape.
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            Entry(R.string.app_more_hives, onHives)
            Entry(R.string.app_more_harvest, onHarvest)
            Entry(R.string.app_more_register, onRegister)
            Entry(R.string.app_more_templates, onTemplates)
            // GD-06: the growing degree sum of the weather stations.
            Entry(R.string.app_more_weather, onWeather)
            // SY-20: a dot while the last sync left notices the user has not seen.
            Entry(R.string.app_more_sync, onSync, dot = unreadSyncNotices)
            Entry(R.string.app_more_people, onPeople)
            Entry(R.string.app_more_settings, onSettings)
            // UM-01, UM-04: the manual is part of both views, so nothing here asks the view.
            Entry(R.string.app_more_manual, onManual)
            Entry(R.string.app_more_about, onAbout)
        }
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
