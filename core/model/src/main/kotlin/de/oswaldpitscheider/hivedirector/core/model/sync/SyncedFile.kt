package de.oswaldpitscheider.hivedirector.core.model.sync

import java.security.MessageDigest
import java.time.Instant

/**
 * ADR 0039: the sync file as this device left it after its last successful sync, so a run without changes can stop
 * after reading the file. [lastSyncAt] is this device's last sync as written in that file. [yearHashes] are the
 * fingerprints of the year files (SY-24) this device has merged: year to SHA-256 of the file's text. [copyStamps] are the
 * stamps of the conflict copies (SY-26) merged so far: file name to [ConflictCopy.stamp]. [skippedCopies] are the copies
 * that were damaged or too new (SY-28): file name to `formatVersion:stamp`, see [skipKey]; they are never merged, so never offered for deletion.
 * [yearStamps] are the stamps of the year files in the folder (SY-39): year to size and time of the last change.
 */
data class SyncedFile(val fingerprint: String, val lastSyncAt: Instant, val yearHashes: Map<Int, String> = emptyMap(), val copyStamps: Map<String, String> = emptyMap(), val skippedCopies: Map<String, String> = emptyMap(), val yearStamps: Map<Int, String> = emptyMap()) {
    companion object {
        /** SY-28: the remembered value of a skipped copy; the format version makes an app update read it again. */
        fun skipKey(stamp: String): String = "${SyncFileCodec.FORMAT_VERSION}:$stamp"

        /** SHA-256 of [text], with the format version, so the first run after an app update is a full one. */
        fun fingerprint(text: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            return "${SyncFileCodec.FORMAT_VERSION}:" + digest.joinToString("") { "%02x".format(it) }
        }
    }
}
