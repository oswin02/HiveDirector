package de.oswaldpitscheider.hivedirector.core.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import de.oswaldpitscheider.hivedirector.core.ui.R
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** A time of day picked from a clock, as the device writes it; an empty [time] shows an empty field, and with [onClear] the dialog offers to empty it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(label: String, time: LocalTime?, onPick: (LocalTime) -> Unit, onClear: (() -> Unit)? = null) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val formatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val text = time?.let(formatter::format).orEmpty()
    Box {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
        )
        // As in the date field: the tap area lies on top and says what the field shows.
        Box(
            Modifier
                .matchParentSize()
                .clickable(role = Role.Button) { picking = true }
                .semantics { contentDescription = listOfNotNull(label, text.ifEmpty { null }).joinToString(", ") },
        )
    }
    if (picking) {
        val start = time ?: LocalTime.of(8, 0)
        val picker = rememberTimePickerState(initialHour = start.hour, initialMinute = start.minute, is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current))
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text(label) },
            // The clock face does not fit next to the title in landscape; there the hours and minutes are typed.
            text = { if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) TimeInput(picker) else TimePicker(picker) },
            confirmButton = {
                TextButton(onClick = {
                    onPick(LocalTime.of(picker.hour, picker.minute))
                    picking = false
                }) { Text(stringResource(R.string.core_ui_ok)) }
            },
            dismissButton = {
                Row {
                    if (onClear != null && time != null) {
                        TextButton(onClick = {
                            onClear()
                            picking = false
                        }) { Text(stringResource(R.string.core_ui_clear)) }
                    }
                    TextButton(onClick = { picking = false }) { Text(stringResource(R.string.core_ui_cancel)) }
                }
            },
        )
    }
}
