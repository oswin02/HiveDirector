package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.core.content.FileProvider

/** Shares the CSV of the sales of a batch from the cache (SA-12); its own class so it never clashes with another provider. */
class SalesFileProvider : FileProvider()
