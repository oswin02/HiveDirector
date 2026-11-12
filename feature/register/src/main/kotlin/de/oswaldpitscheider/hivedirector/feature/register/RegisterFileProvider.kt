package de.oswaldpitscheider.hivedirector.feature.register

import androidx.core.content.FileProvider

/** Shares the register PDF from the cache (TR-05); its own class so it never clashes with another provider. */
class RegisterFileProvider : FileProvider()
