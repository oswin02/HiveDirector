package de.oswaldpitscheider.hivedirector.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.layout.LocalSnackbarBottomInset
import de.oswaldpitscheider.hivedirector.feature.about.rememberOpenManual
import de.oswaldpitscheider.hivedirector.feature.sync.unreadSyncNotices
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Bottom bar or navigation rail (LS-01), scan button (LS-02) and the screen on top of the back stack. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiveDirectorApp(
    backStack: AppBackStack,
    onExit: () -> Unit,
    /** BU-02: the extended view shows the area Business in the bar. */
    extendedView: Boolean = true,
    noPositionShared: Boolean = false,
    onDismissNoPositionShared: () -> Unit = {},
    resolvingShared: Boolean = false,
    onCancelLookup: () -> Unit = {},
) {
    val state by backStack.state.collectAsState()
    val unreadSyncNotices = unreadSyncNotices()
    val openManual = rememberOpenManual()

    // NavDisplay handles back only while the tab has more than one screen.
    BackHandler(enabled = state.entries.size == 1) {
        if (!backStack.back()) onExit()
    }

    // LS-01: the bottom bar in a compact window, as before; a navigation rail from medium width (ADR 0031).
    val rail = currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    // LF-10: the bottom bar makes way for the open keyboard, so the screen above it keeps the space.
    val type = when {
        rail -> NavigationSuiteType.NavigationRail
        WindowInsets.isImeVisible -> NavigationSuiteType.None
        else -> NavigationSuiteType.NavigationBar
    }
    NavigationSuiteScaffold(
        navigationSuiteType = type,
        navigationItems = {
            NavArea.shown(extendedView).forEach { area ->
                NavigationSuiteItem(
                    selected = area == state.area,
                    onClick = { backStack.selectArea(area) },
                    icon = { Icon(painterResource(area.icon), contentDescription = null) },
                    label = { Text(stringResource(area.label)) },
                    navigationSuiteType = type,
                    badge = if (area == NavArea.MORE && unreadSyncNotices) ({ Badge() }) else null,
                )
            }
        },
        // LS-02: the scan button on the start screens, the colony list of an apiary and the colony and hive detail, floating above the bar or at the top of the rail.
        primaryActionContent = {
            if (state.showsScanButton) {
                FloatingActionButton(onClick = { backStack.navigate(state.scanRoute) }) {
                    Icon(painterResource(UiR.drawable.ic_qr_code_scanner), stringResource(R.string.app_scan_hive))
                }
            }
        },
    ) {
        // LS-02: in a compact window the scan button floats over the screen, so messages move above it.
        CompositionLocalProvider(LocalSnackbarBottomInset provides if (!rail && state.showsScanButton) ScanButtonSpace else 0.dp) {
            NavDisplay(
                backStack = state.entries,
                onBack = { backStack.back() },
                // Each screen keeps its own saved state and ViewModels while it is on the back stack.
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    businessAreaEntries(backStack)
                    beesAreaEntries(backStack, selected = { state.selected })
                    dueAreaEntries(backStack, selected = { state.selected })
                    harvestAreaEntries(backStack)
                    moreAreaEntries(backStack, openManual, unreadSyncNotices)
                },
            )
        }
    }
    // AL-05: a shared Google Maps short link is being looked up.
    if (resolvingShared) {
        AlertDialog(
            onDismissRequest = onCancelLookup,
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(16.dp))
                    Text(stringResource(R.string.app_shared_resolving))
                }
            },
            confirmButton = { TextButton(onClick = onCancelLookup) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
    // AL-05: a shared place without a position says how to copy the coordinates.
    if (noPositionShared) {
        NoticeDialog(
            title = stringResource(R.string.app_shared_no_position_title),
            text = stringResource(R.string.app_shared_no_position_text),
            onDismiss = onDismissNoPositionShared,
        )
    }
}

/** The floating scan button (56 dp) and its margin to the bottom bar (16 dp). */
private val ScanButtonSpace = 72.dp
