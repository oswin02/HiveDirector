package de.oswaldpitscheider.hivedirector.feature.inspections

import androidx.core.content.FileProvider

/** Shares a photo from the attachment storage (PH-03); its own class so it never clashes with another provider. */
class PhotoFileProvider : FileProvider()
