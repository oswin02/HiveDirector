package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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

/**
 * A date picked from a calendar. Days after [latest] or before [earliest] cannot be picked (e.g. HM-36,
 * IN-02, RM-14, RM-15). An empty [date] shows an empty field; with [onClear] the dialog offers to empty it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    error: String?,
    onPick: (LocalDate) -> Unit,
    latest: LocalDate? = null,
    earliest: LocalDate? = null,
    onClear: (() -> Unit)? = null,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val formatter = rememberDateFormatter()
    val text = date?.let(formatter::format).orEmpty()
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
                .semantics { contentDescription = listOfNotNull(label, text.ifEmpty { null }, error).joinToString(", ") },
        )
    }
    if (picking) {
        val last = latest?.toEpochMillis()
        val first = earliest?.toEpochMillis()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: earliest ?: latest)?.toEpochMillis(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    (last == null || utcTimeMillis <= last) && (first == null || utcTimeMillis >= first)

                override fun isSelectableYear(year: Int) =
                    (latest == null || year <= latest.year) && (earliest == null || year >= earliest.year)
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
                Row {
                    if (onClear != null && date != null) {
                        TextButton(onClick = {
                            onClear()
                            picking = false
                        }) { Text(stringResource(R.string.core_ui_clear)) }
                    }
                    TextButton(onClick = { picking = false }) { Text(stringResource(R.string.core_ui_cancel)) }
                }
            },
        ) { DatePicker(pickerState) }
    }
}

// The date picker works with midnight UTC of the picked day.
private fun LocalDate.toEpochMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
