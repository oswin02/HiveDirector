package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import de.oswaldpitscheider.hivedirector.core.ui.component.NearbyApiaryButton
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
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
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * LO-04, LO-15: every apiary with what it needs; tapping one shows its colonies.
 * As the start of "Apiaries" (LO-05) it has no back arrow.
 */
@Composable
internal fun ApiaryOverviewScreen(
    onAdd: () -> Unit,
    /** LO-18: the apiary tapped and the apiaries shown, in their order, to swipe through. */
    onOpen: (apiaryId: UUID, shown: List<UUID>) -> Unit,
    /** AC-17: the contacts, from the menu. */
    onContacts: () -> Unit,
    /** AM-04: all apiaries on one map. */
    onMap: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    /** LO-05: the switch "Colonies | Apiaries" of the area Bees, from `:app`. */
    beesSwitch: @Composable () -> Unit = {},
    viewModel: ApiaryOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val contactFilter by viewModel.contactFilter.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.hives_apiaries), onBack) {
                // AL-18: opens the colonies of the apiary at the phone's position.
                NearbyApiaryButton(onFound = { id ->
                    val shown = (state as? ScreenState.Content)?.value?.map { it.id }.orEmpty()
                    onOpen(id, apiariesToSwipe(id, shown))
                })
                IconButton(onClick = onMap) {
                    Icon(painterResource(UiR.drawable.ic_map), stringResource(R.string.hives_apiary_map))
                }
                IconButton(onClick = onAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_apiary_add))
                }
                OverviewMenu(onContacts)
            }
        },
    ) { padding ->
        val navigate = rememberNavigate()
        Column(Modifier.padding(padding)) {
            beesSwitch()
            // AC-08: only once a contact has apiaries.
            if (contactFilter.options.isNotEmpty()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    PickerField(
                        label = stringResource(R.string.hives_contact),
                        options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.hives_contact_filter_all)) + contactFilter.options,
                        selected = contactFilter.selected,
                        onSelect = viewModel::filterByContact,
                    )
                }
            }
            StateContent(
                state = state,
                empty = {
                    EmptyMessage(stringResource(if (contactFilter.selected != null) UiR.string.core_ui_no_matches else R.string.hives_apiaries_empty))
                },
            ) { apiaries ->
                LazyColumn {
                    items(apiaries, key = { it.id }) { apiary -> ApiaryRow(apiary, onNavigate = navigate) { onOpen(apiary.id, apiaries.map { it.id }) } }
                }
            }
        }
    }
}

@Composable
private fun OverviewMenu(onContacts: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) { Icon(painterResource(UiR.drawable.ic_more_vert), stringResource(UiR.string.core_ui_more_actions)) }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(text = { Text(stringResource(R.string.hives_contacts)) }, onClick = { open = false; onContacts() })
    }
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

/** AL-18: the apiaries to swipe through when opening [id]: the ones shown, or [id] alone when it is not among them. */
internal fun apiariesToSwipe(id: UUID, shown: List<UUID>): List<UUID> = if (id in shown) shown else listOf(id)
