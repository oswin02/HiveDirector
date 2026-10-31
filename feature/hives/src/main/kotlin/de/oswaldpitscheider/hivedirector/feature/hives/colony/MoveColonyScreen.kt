package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@Composable
internal fun MoveColonyScreen(
    id: UUID,
    onClose: () -> Unit,
    viewModel: MoveColonyViewModel = hiltViewModel<MoveColonyViewModel, MoveColonyViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.currentHiveName == null && !state.loading) R.string.hives_place else R.string.hives_move_title
    Scaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(state.colonyName)
            state.currentHiveName?.let { Text(stringResource(R.string.hives_move_current, it)) }
            if (state.freeHives.isEmpty()) {
                EmptyMessage(stringResource(R.string.hives_move_no_free))
                return@Column
            }
            DropdownField(
                label = stringResource(if (state.currentHiveName == null) R.string.hives_colony_hive else R.string.hives_move_target),
                options = state.freeHives.map { it.id to it.name },
                selected = state.hiveId,
                onSelect = { it?.let(viewModel::selectHive) },
                error = state.errors[MoveField.HIVE]?.let { stringResource(it.message()) },
            )
            DateField(
                date = state.date,
                today = state.today,
                error = state.errors[MoveField.DATE]?.let { stringResource(it.message()) },
                onPick = viewModel::setDate,
            )
            Button(onClick = viewModel::save, enabled = state.canSave, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(UiR.string.core_ui_save))
            }
        }
    }
}

/** HM-36: days after [today] cannot be picked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(date: LocalDate, today: LocalDate, error: String?, onPick: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    Box {
        OutlinedTextField(
            value = formatter.format(date),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.hives_move_date)) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )
        // The read-only field does not report clicks itself.
        Box(Modifier.matchParentSize().clickable { picking = true })
    }
    if (picking) {
        val lastDay = today.toEpochMillis()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.toEpochMillis(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= lastDay

                override fun isSelectableYear(year: Int) = year <= today.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onPick(it.toLocalDate()) }
                    picking = false
                }) { Text(stringResource(UiR.string.core_ui_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(UiR.string.core_ui_cancel)) }
            },
        ) { DatePicker(pickerState) }
    }
}

// The date picker works with midnight UTC of the picked day.
private fun LocalDate.toEpochMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDate(): LocalDate = LocalDate.ofInstant(Instant.ofEpochMilli(this), ZoneOffset.UTC)

@StringRes
private fun ValidationError.message(): Int = when (this) {
    ValidationError.DATE_IN_FUTURE -> R.string.hives_error_date_future
    ValidationError.END_BEFORE_START -> R.string.hives_error_date_before_move_in
    ValidationError.PLACEMENT_OVERLAPS -> R.string.hives_error_overlap
    else -> R.string.hives_error_hive_taken
}
