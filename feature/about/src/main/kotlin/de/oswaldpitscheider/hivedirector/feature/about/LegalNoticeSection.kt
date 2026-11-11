package de.oswaldpitscheider.hivedirector.feature.about

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** AB-06, AB-08, AB-09: who provides the app, the support period and that treatments are not the official register. */
@Composable
internal fun LegalNoticeSection() {
    Text(
        stringResource(R.string.about_legal_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
    LegalParagraph(stringResource(R.string.about_legal_provider))
    LegalParagraph(stringResource(R.string.about_legal_support))
    LegalParagraph(stringResource(R.string.about_legal_register))
}

@Composable
private fun LegalParagraph(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
}
