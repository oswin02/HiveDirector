package de.oswaldpitscheider.hivedirector.feature.about

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/** AB-06, AB-08, AB-09: who provides the app, the support period and that treatments are not the official register. */
@Composable
internal fun LegalNoticeSection() {
    Section(stringResource(R.string.about_legal_title))
    BodyText(stringResource(R.string.about_legal_provider))
    BodyText(stringResource(R.string.about_legal_support))
    BodyText(stringResource(R.string.about_legal_register))
}
