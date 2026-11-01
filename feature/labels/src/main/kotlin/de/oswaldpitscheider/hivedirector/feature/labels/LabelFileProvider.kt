package de.oswaldpitscheider.hivedirector.feature.labels

import androidx.core.content.FileProvider

/** Shares the label PDF from the cache (QR-16); its own class so it never clashes with another provider. */
class LabelFileProvider : FileProvider()
