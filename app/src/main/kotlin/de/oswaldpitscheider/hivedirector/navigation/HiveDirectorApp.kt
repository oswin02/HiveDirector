package de.oswaldpitscheider.hivedirector.navigation

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchDetailRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchListRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.ColonyHarvest
import de.oswaldpitscheider.hivedirector.feature.harvest.harvestEntries
import de.oswaldpitscheider.hivedirector.feature.hives.ApiaryListRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyDetailRoute
import de.oswaldpitscheider.hivedirector.feature.hives.hivesEntries
import de.oswaldpitscheider.hivedirector.feature.inspections.InspectionEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.history.ColonyInspections
import de.oswaldpitscheider.hivedirector.feature.inspections.inspectionsEntries
import de.oswaldpitscheider.hivedirector.feature.reminders.ReminderEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.TreatmentEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.ColonyCare
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.ColonyWithdrawalNotice
import de.oswaldpitscheider.hivedirector.feature.reminders.permission.NotificationPermissionStatus
import de.oswaldpitscheider.hivedirector.feature.reminders.remindersEntries
import de.oswaldpitscheider.hivedirector.feature.settings.SettingsRoute
import de.oswaldpitscheider.hivedirector.feature.settings.settingsEntries
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Bottom bar, scan button and the screen on top of the back stack. */
@Composable
fun HiveDirectorApp(backStack: AppBackStack, onExit: () -> Unit) {
    val state by backStack.state.collectAsState()

    // NavDisplay handles back only while the tab has more than one screen.
    BackHandler(enabled = state.entries.size == 1) {
        if (!backStack.back()) onExit()
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                TopLevelDestination.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == state.selected,
                        onClick = { backStack.select(tab) },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (state.showsScanButton) {
                FloatingActionButton(onClick = { backStack.navigate(ScannerRoute) }) {
                    Icon(painterResource(UiR.drawable.ic_qr_code_scanner), stringResource(R.string.scan_hive))
                }
            }
        },
    ) { padding ->
        NavDisplay(
            backStack = state.entries,
            // Screens with their own top bar must not add the system bar insets a second time.
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            onBack = { backStack.back() },
            // Each screen keeps its own saved state and ViewModels while it is on the back stack.
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                // Placeholder until the scanner exists in M7.
                entry<MoreRoute> {
                    MoreScreen(
                        onApiaries = { backStack.navigate(ApiaryListRoute) },
                        onHarvest = { backStack.navigate(BatchListRoute) },
                        onSettings = { backStack.navigate(SettingsRoute) },
                    )
                }
                entry<ScannerRoute> { ComingLater(R.string.scanner_title) }
                hivesEntries(
                    navigate = backStack::navigate,
                    back = { backStack.back() },
                    colonyNotices = { colonyId -> ColonyWithdrawalNotice(colonyId) },
                    colonySections = { colonyId -> ColonySections(colonyId, backStack::navigate) },
                )
                inspectionsEntries(back = { backStack.back() })
                remindersEntries(
                    navigate = backStack::navigate,
                    back = { backStack.back() },
                    openColony = { backStack.navigate(ColonyDetailRoute(it)) },
                )
                settingsEntries(back = { backStack.back() }, permissions = { NotificationPermissionStatus() })
                harvestEntries(navigate = backStack::navigate, back = { backStack.back() })
            },
        )
    }
}

/** The parts of the colony detail that belong to other features (architecture: slots filled by `:app`). */
@Composable
private fun ColonySections(colonyId: UUID, navigate: (NavKey) -> Unit) {
    Column {
        ColonyInspections(
            colonyId = colonyId,
            onAdd = { navigate(InspectionEditRoute(colonyId, null)) },
            onOpen = { navigate(InspectionEditRoute(colonyId, it)) },
        )
        ColonyCare(
            colonyId = colonyId,
            onAddTreatment = { navigate(TreatmentEditRoute(colonyId, null)) },
            onOpenTreatment = { navigate(TreatmentEditRoute(colonyId, it)) },
            onAddReminder = { navigate(ReminderEditRoute(null, colonyId)) },
            onOpenReminder = { navigate(ReminderEditRoute(it)) },
        )
        ColonyHarvest(colonyId = colonyId, onOpenBatch = { navigate(BatchDetailRoute(it)) })
    }
}

@Composable
private fun ComingLater(@StringRes title: Int) {
    EmptyMessage("${stringResource(title)}\n${stringResource(R.string.coming_in_later_version)}")
}
