package de.oswaldpitscheider.hivedirector.feature.evaluations

import androidx.core.content.FileProvider

/** Shares the CSV of an evaluation table from the cache (EV-10); its own class so it never clashes with another provider. */
class EvaluationsFileProvider : FileProvider()
