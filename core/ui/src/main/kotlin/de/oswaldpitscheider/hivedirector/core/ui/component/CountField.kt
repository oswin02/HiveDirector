package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import de.oswaldpitscheider.hivedirector.core.model.calculation.WholeNumberSteps
import de.oswaldpitscheider.hivedirector.core.ui.R
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp

/** A whole-number field with the buttons "−" and "+" next to it, e.g. for the combs of a honey removal (HV-13). */
@Composable
fun CountField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    error: String? = null,
    hint: String? = null,
) {
    val fewer = stringResource(R.string.core_ui_fewer)
    val more = stringResource(R.string.core_ui_more)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        FilledTonalIconButton(
            onClick = { onValueChange(WholeNumberSteps.step(value, -1, range)) },
            modifier = Modifier.padding(top = 8.dp).semantics { contentDescription = fewer },
        ) { Text("−") }
        FormTextField(label, value, onValueChange, error = error, wholeNumber = true, hint = hint, modifier = Modifier.weight(1f))
        FilledTonalIconButton(
            onClick = { onValueChange(WholeNumberSteps.step(value, +1, range)) },
            modifier = Modifier.padding(top = 8.dp).semantics { contentDescription = more },
        ) { Text("+") }
    }
}
