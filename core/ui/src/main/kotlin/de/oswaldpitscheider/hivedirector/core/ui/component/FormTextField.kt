package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

/** Full-width text field with its error message below, as used by every form. [wholeNumber] opens the number pad. */
@Composable
fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true,
    wholeNumber: Boolean = false,
    /** Shown below the field while there is no [error]. */
    hint: String? = null,
    /** QR-41: the field takes no more characters; null for no limit. */
    maxLength: Int? = null,
    /** Shown in grey while the field is empty, e.g. a suggestion. */
    placeholder: String? = null,
    /** AC-01: e.g. the phone pad for a number; null keeps the keyboard of [wholeNumber]. */
    keyboardType: KeyboardType? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { typed -> onValueChange(if (maxLength == null) typed else limitInput(value, typed, maxLength)) },
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        isError = error != null,
        supportingText = (error ?: hint)?.let { { Text(it) } },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType ?: if (wholeNumber) KeyboardType.Number else KeyboardType.Unspecified,
            imeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** QR-41: [typed] cut to [max] characters; a longer value from before only gets shorter. */
fun limitInput(previous: String, typed: String, max: Int): String = when {
    typed.length <= max -> typed
    typed.length < previous.length -> typed
    previous.length > max -> previous
    else -> typed.take(max)
}
