package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.NoteChip
import de.oswaldpitscheider.hivedirector.core.ui.component.NoteTone
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * LO-04: every apiary with what it needs; tapping one shows its colonies. Also leads to all colonies and all hives.
 * As the start of "Apiaries" (LO-05) it has no back arrow.
 */
@Composable
internal fun ApiaryOverviewScreen(
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    onAllColonies: () -> Unit,
    onAllHives: () -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: ApiaryOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = { AppTopBar(stringResource(R.string.hives_apiaries), onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_apiary_add))
            }
        },
    ) { padding ->
        val navigate = rememberNavigate()
        StateContent(
            state = state,
            modifier = Modifier.padding(padding),
            empty = {
                LazyColumn {
                    item { Shortcuts(onAllColonies, onAllHives) }
                    item { EmptyMessage(stringResource(R.string.hives_apiaries_empty)) }
                }
            },
        ) { apiaries ->
            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                item { Shortcuts(onAllColonies, onAllHives) }
                items(apiaries, key = { it.id }) { apiary -> ApiaryRow(apiary, onNavigate = navigate) { onOpen(apiary.id) } }
            }
        }
    }
}

@Composable
private fun Shortcuts(onAllColonies: () -> Unit, onAllHives: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(R.string.hives_all_colonies)) },
        leadingContent = { Icon(painterResource(UiR.drawable.ic_emoji_nature), null) },
        modifier = Modifier.clickable(onClick = onAllColonies),
    )
    ListItem(
        headlineContent = { Text(stringResource(R.string.hives_all_hives)) },
        leadingContent = { Icon(painterResource(UiR.drawable.ic_hive), null) },
        modifier = Modifier.clickable(onClick = onAllHives),
    )
    HorizontalDivider()
}

@Composable
private fun ApiaryRow(apiary: ApiaryOverviewItem, onNavigate: (String) -> Unit, onClick: () -> Unit) {
    ListItem(
        leadingContent = { Icon(painterResource(UiR.drawable.ic_location_on), null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(apiary.name) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    listOfNotNull(
                        pluralStringResource(R.plurals.hives_apiary_colonies, apiary.activeColonies, apiary.activeColonies),
                        apiary.locationText,
                    ).joinToString(" · "),
                )
                if (apiary.overdueInspections > 0) {
                    NoteChip(pluralStringResource(R.plurals.hives_apiary_overdue, apiary.overdueInspections, apiary.overdueInspections), NoteTone.ERROR)
                }
                if (apiary.runningWithdrawals > 0) {
                    NoteChip(pluralStringResource(R.plurals.hives_apiary_withdrawals, apiary.runningWithdrawals, apiary.runningWithdrawals), NoteTone.TERTIARY)
                }
            }
        },
        // AL-10: only an apiary with coordinates can be navigated to.
        trailingContent = apiary.navigateLink?.let { link ->
            {
                IconButton(onClick = { onNavigate(link) }) {
                    Icon(painterResource(UiR.drawable.ic_directions), stringResource(R.string.hives_navigate))
                }
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}
