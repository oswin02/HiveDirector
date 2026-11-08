package de.oswaldpitscheider.hivedirector.feature.reminders.colony

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueDateCalculator
import de.oswaldpitscheider.hivedirector.core.ui.component.ShowAllButton
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import java.time.LocalDate
import java.util.UUID

@Composable
private fun colonyCare(colonyId: UUID): ColonyCareViewModel =
    hiltViewModel<ColonyCareViewModel, ColonyCareViewModel.Factory>(key = "care/$colonyId", creationCallback = { it.create(colonyId) })

/** RM-13: a clearly visible notice while a withdrawal period of the colony is active. Shown on the colony detail. */
@Composable
fun ColonyWithdrawalNotice(colonyId: UUID, viewModel: ColonyCareViewModel = colonyCare(colonyId)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val until = state.withdrawalUntil ?: return
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.reminders_withdrawal_active, rememberDateFormatter().format(until)),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(R.string.reminders_withdrawal_active_hint), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** HM-41: the open tasks of the colony with the action to add one; first below the colony's facts. */
@Composable
fun ColonyTasks(
    colonyId: UUID,
    onAddTask: () -> Unit,
    onOpenTask: (UUID) -> Unit,
    viewModel: ColonyCareViewModel = colonyCare(colonyId),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) return
    Column {
        SectionTitle(stringResource(R.string.reminders_colony_tasks))
        OutlinedButton(onClick = onAddTask, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(stringResource(R.string.reminders_task_add))
        }
        state.tasks.forEach { OpenTaskItem(it, onOpenTask) }
    }
}

/** An open task with its due date, marked when overdue, and its person in charge (HM-41, WA-21, HV-31). */
@Composable
internal fun OpenTaskItem(row: OpenTaskRow, onOpen: (UUID) -> Unit) {
    val date = rememberDateFormatter().format(row.dueDate)
    ListItem(
        headlineContent = { Text(row.title) },
        supportingContent = {
            val due = if (row.overdue) stringResource(R.string.reminders_due_overdue, date) else date
            Text(listOfNotNull(due, row.personName).joinToString(" · "))
        },
        modifier = Modifier.clickable { onOpen(row.id) },
    )
    HorizontalDivider()
}

/**
 * HM-41: the treatments running or started this year with the action to add one; [onShowAll] opens the colony
 * history. Shown on the colony detail.
 */
@Composable
fun ColonyTreatments(
    colonyId: UUID,
    onAddTreatment: () -> Unit,
    onOpenTreatment: (UUID) -> Unit,
    onShowAll: () -> Unit,
    viewModel: ColonyCareViewModel = colonyCare(colonyId),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) return
    val dates = rememberDateFormatter()
    Column {
        SectionTitle(stringResource(R.string.reminders_treatments))
        OutlinedButton(onClick = onAddTreatment, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(stringResource(R.string.reminders_treatment_add))
        }
        if (state.treatments.isEmpty() && !state.moreTreatments) Hint(stringResource(R.string.reminders_treatments_empty))
        state.treatments.forEach { row ->
            // WA-02, WA-14: where and who treated, next to the dates.
            val period = listOfNotNull(treatmentPeriod(row.date, row.endDate), row.apiaryName, row.personName).joinToString(" · ")
            ListItem(
                headlineContent = { Text(row.product) },
                supportingContent = {
                    Text("$period · ${stringResource(R.string.reminders_treatment_withdrawal_end, dates.format(row.withdrawalEnd))}")
                },
                modifier = Modifier.clickable { onOpenTreatment(row.id) },
            )
            HorizontalDivider()
        }
        if (state.moreTreatments) ShowAllButton(onShowAll)
    }
}

/** HM-42: a treatment in the colony history, with its kind, dates, product and end of withdrawal; tapping opens it. */
@Composable
fun TreatmentHistoryRow(treatment: Treatment, onOpen: (UUID) -> Unit) {
    val withdrawalEnd = rememberDateFormatter().format(DueDateCalculator.withdrawalEnd(treatment))
    ListItem(
        overlineContent = { Text(stringResource(R.string.reminders_treatment_kind)) },
        headlineContent = { Text(treatment.product) },
        supportingContent = {
            Text("${treatmentPeriod(treatment.date, treatment.endDate)} · ${stringResource(R.string.reminders_treatment_withdrawal_end, withdrawalEnd)}")
        },
        modifier = Modifier.clickable { onOpen(treatment.meta.id) },
    )
}

@Composable
private fun treatmentPeriod(from: LocalDate, to: LocalDate?): String {
    val dates = rememberDateFormatter()
    return listOfNotNull(dates.format(from), to?.let(dates::format)).joinToString(" – ")
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
