package de.oswaldpitscheider.hivedirector.feature.reminders.subject

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.OpenTaskItem
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.SectionTitle
import java.util.UUID

/**
 * The open tasks of [subject] under the title "Tasks" (WA-21). With [onAddTask] the button "Add task" stands above them
 * and the section is always shown; without it, a subject without open tasks shows nothing.
 */
@Composable
fun SubjectTasks(
    subject: TaskSubject,
    onOpenTask: (UUID) -> Unit,
    modifier: Modifier = Modifier,
    onAddTask: (() -> Unit)? = null,
    viewModel: SubjectTasksViewModel = hiltViewModel<SubjectTasksViewModel, SubjectTasksViewModel.Factory>(
        key = "tasks/$subject",
        creationCallback = { it.create(subject) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading || (onAddTask == null && state.tasks.isEmpty())) return
    Column(modifier) {
        SectionTitle(stringResource(R.string.reminders_colony_tasks))
        onAddTask?.let {
            OutlinedButton(onClick = it, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(stringResource(R.string.reminders_task_add))
            }
        }
        state.tasks.forEach { OpenTaskItem(it, onOpenTask) }
    }
}
