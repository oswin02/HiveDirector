package de.oswaldpitscheider.hivedirector.feature.time

import androidx.core.content.FileProvider

/** Shares the CSV of the working time from the cache (TT-07); its own class so it never clashes with another provider. */
class TimeFileProvider : FileProvider()
