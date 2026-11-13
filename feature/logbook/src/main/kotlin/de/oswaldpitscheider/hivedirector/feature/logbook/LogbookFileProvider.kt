package de.oswaldpitscheider.hivedirector.feature.logbook

import androidx.core.content.FileProvider

/** Shares the CSV and the PDF of the trips from the cache (VL-08); its own class so it never clashes with another provider. */
class LogbookFileProvider : FileProvider()
