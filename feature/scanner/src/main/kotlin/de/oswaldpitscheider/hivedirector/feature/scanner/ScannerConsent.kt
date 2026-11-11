package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * Shows [content] only after the beekeeper agreed to the data of Google's scanning library (QR-55, ADR 0066). Before, no
 * camera view is composed, so ML Kit is not used; [ScannerConsentExplanation] asks. While the answer is read, nothing shows.
 */
@Composable
internal fun ScannerConsentGate(agreed: Boolean?, onAgree: () -> Unit, content: @Composable () -> Unit) {
    when (agreed) {
        true -> content()
        false -> ScannerConsentExplanation(onAgree, Modifier.padding(16.dp))
        null -> Unit
    }
}

@Composable
internal fun ScannerConsentExplanation(onAgree: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.scanner_consent_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.scanner_consent_why), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onAgree) { Text(stringResource(R.string.scanner_consent_agree)) }
    }
}
