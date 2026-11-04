package de.oswaldpitscheider.hivedirector.feature.reminders.due

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import java.util.UUID

/** WA-16, WA-17: all done tasks, the most recently done first; a list that builds only its visible rows. */
@Composable
internal fun DoneTasksScreen(onOpenTask: (UUID) -> Unit, onClose: () -> Unit, viewModel: DoneTasksViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.reminders_done_title), onBack = onClose) }) { padding ->
        when {
            state.loading -> LoadingIndicator(Modifier.padding(padding))
            state.done.isEmpty() -> EmptyMessage(stringResource(R.string.reminders_done_empty), Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding)) {
                doneItems(state.done, onOpenTask, onReopen = { viewModel.setDone(it, false) }, onToggle = viewModel::toggle)
            }
        }
    }
}
