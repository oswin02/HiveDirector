package de.oswaldpitscheider.hivedirector.core.model.sync

import java.security.MessageDigest

/** The hash that names an attachment file (AT-04). */
object Sha256 {
    fun hex(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
