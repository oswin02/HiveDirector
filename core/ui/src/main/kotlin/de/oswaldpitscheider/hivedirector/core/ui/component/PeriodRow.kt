package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.R

/** LF-26: "‹ Previous", the period and "Next ›" in one row; "Next" is disabled in the current period. */
@Composable
fun PeriodRow(label: String, onPrevious: () -> Unit, onNext: () -> Unit, canGoNext: Boolean, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onPrevious) { Text("‹ " + stringResource(R.string.core_ui_previous)) }
        Text(label, style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = onNext, enabled = canGoNext) { Text(stringResource(R.string.core_ui_next) + " ›") }
    }
}
