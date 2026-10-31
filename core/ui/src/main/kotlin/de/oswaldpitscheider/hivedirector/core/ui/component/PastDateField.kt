package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import de.oswaldpitscheider.hivedirector.core.ui.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Dates as the device's language writes them, e.g. "31.10.2026" or "Oct 31, 2026". */
@Composable
fun rememberDateFormatter(): DateTimeFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

/** A date picked from a calendar. Days after [today] cannot be picked (e.g. HM-36, IN-02). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastDateField(label: String, date: LocalDate, today: LocalDate, error: String?, onPick: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val formatter = rememberDateFormatter()
    val text = formatter.format(date)
    Box {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )
        // The read-only field does not report clicks itself. This tap area lies on top and hides the field
        // from screen readers, so it says what the field shows.
        Box(
            Modifier
                .matchParentSize()
                .clickable(role = Role.Button) { picking = true }
                .semantics { contentDescription = listOfNotNull(label, text, error).joinToString(", ") },
        )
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
                }) { Text(stringResource(R.string.core_ui_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(R.string.core_ui_cancel)) }
            },
        ) { DatePicker(pickerState) }
    }
}

// The date picker works with midnight UTC of the picked day.
private fun LocalDate.toEpochMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
