package de.oswaldpitscheider.hivedirector.feature.harvest.book

import androidx.core.content.FileProvider

/** Shares the operation book from the cache (HQ-11); its own class so it never clashes with another provider. */
class QualityBookFileProvider : FileProvider()
