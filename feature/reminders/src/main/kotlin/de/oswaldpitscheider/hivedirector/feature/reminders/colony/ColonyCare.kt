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

/** HM-41: the open tasks of the colony below its actions (HM-44); nothing while it has none. */
@Composable
fun ColonyTasks(
    colonyId: UUID,
    onOpenTask: (UUID) -> Unit,
    viewModel: ColonyCareViewModel = colonyCare(colonyId),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading || state.tasks.isEmpty()) return
    Column {
        SectionTitle(stringResource(R.string.reminders_colony_tasks))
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
 * HM-42, HM-45: a treatment in the colony history and under "Recent", with its kind, dates, apiary and person (WA-14,
 * WA-02), product and end of withdrawal; tapping opens it.
 */
@Composable
fun TreatmentHistoryRow(treatment: Treatment, onOpen: (UUID) -> Unit) {
    val state by colonyCare(treatment.colonyId).state.collectAsStateWithLifecycle()
    val row = state.treatmentsById[treatment.meta.id]
    val withdrawalEnd = rememberDateFormatter().format(DueDateCalculator.withdrawalEnd(treatment))
    val period = listOfNotNull(treatmentPeriod(treatment.date, treatment.endDate), row?.apiaryName, row?.personName).joinToString(" · ")
    ListItem(
        overlineContent = { Text(stringResource(R.string.reminders_treatment_kind)) },
        headlineContent = { Text(treatment.product) },
        supportingContent = {
            Text("$period · ${stringResource(R.string.reminders_treatment_withdrawal_end, withdrawalEnd)}")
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


