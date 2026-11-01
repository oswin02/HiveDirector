package de.oswaldpitscheider.hivedirector.feature.sync

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

data object SyncRoute : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.syncEntries(back: () -> Unit) {
    entry<SyncRoute> { SyncScreen(onClose = back) }
}

/** SY-20: true while the last sync left notices the user has not seen. */
@Composable
fun unreadSyncNotices(viewModel: UnreadSyncNoticesViewModel = hiltViewModel()): Boolean {
    val unread by viewModel.unread.collectAsStateWithLifecycle()
    return unread
}
