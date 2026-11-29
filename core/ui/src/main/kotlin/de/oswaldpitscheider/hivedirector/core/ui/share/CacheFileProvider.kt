package de.oswaldpitscheider.hivedirector.core.ui.share

import androidx.core.content.FileProvider

/**
 * Serves the files the app makes for sharing from the folders of its cache listed in `cache_paths.xml` (ADR 0107);
 * its own class so it never clashes with another provider.
 */
class CacheFileProvider : FileProvider()
