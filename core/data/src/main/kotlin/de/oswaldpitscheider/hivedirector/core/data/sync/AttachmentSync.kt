package de.oswaldpitscheider.hivedirector.core.data.sync

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFolder
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** The files next to the sync file, as in docs/04-architecture/sync-format.md ("Format 9"). */
class AttachmentSync @Inject constructor(
    private val files: AttachmentFiles,
    private val folder: AttachmentFolder,
    private val clock: Clock,
    private val log: ErrorLog,
    private val lock: AttachmentLock = AttachmentLock(),
) {
    /**
     * AT-04: writes the files the folder lacks, before the sync file lists them. False when the folder is lost (SY-06).
     * SY-33: a file in the folder whose size is not the one of its record, e.g. cut off by an interrupted write, is written again.
     */
    suspend fun push(uri: String, live: Collection<Attachment>): Boolean {
        val inFolder = folder.sizes(uri) ?: return false
        val local = files.keys()
        live.distinctBy { it.fileKey }.filter { it.fileKey in local && inFolder[it.fileKey] != it.sizeBytes.toLong() }.forEach { attachment ->
            val key = attachment.fileKey
            val bytes = files.read(key) ?: return@forEach
            // A record with a wrong size must not make the file go up on every sync.
            if (inFolder[key] == bytes.size.toLong()) return@forEach
            if (!folder.write(uri, key, bytes)) return false
        }
        return true
    }

    /**
     * AT-05, AT-06: loads the files this device lacks and checks their hash; with [since], only those of attachments changed
     * since then (AT-13, ADR 0096). Returns how many are still missing; a file that
     * is not there yet, or not delivered, is tried again in the next run and is no error.
     */
    suspend fun pull(uri: String, live: Collection<Attachment>, since: Instant? = null): Int {
        val wanted = live.filter { inPeriod(it, since) }
        val inFolder = folder.list(uri)?.keys ?: return wanted.map { it.fileKey }.distinct().count { it !in files.keys() }
        val local = files.keys()
        var missing = 0
        wanted.distinctBy { it.fileKey }.filter { it.fileKey !in local }.forEach { attachment ->
            val key = attachment.fileKey
            val bytes = if (key in inFolder) folder.read(uri, key) else null
            when {
                bytes == null -> missing++
                Sha256.hex(bytes) != attachment.hash -> {
                    files.markDamaged(key)
                    log.problem(ErrorArea.ATTACHMENTS, "Attachment file does not match its hash: $key")
                    missing++
                }
                else -> files.put(key, bytes)
            }
        }
        return missing
    }

    /** AT-14: loads the one file of [attachment] on a tap and checks its hash. False when it did not arrive or does not match. */
    suspend fun load(uri: String, attachment: Attachment): Boolean {
        val key = attachment.fileKey
        if (key in files.keys()) return true
        val bytes = folder.read(uri, key) ?: return false
        if (Sha256.hex(bytes) != attachment.hash) {
            files.markDamaged(key)
            log.problem(ErrorArea.ATTACHMENTS, "Attachment file does not match its hash: $key")
            return false
        }
        files.put(key, bytes)
        return true
    }

    private fun inPeriod(attachment: Attachment, since: Instant?) = since == null || !attachment.meta.updatedAt.isBefore(since)

    /**
     * AT-08: removes files no record refers to ([referenced] holds the keys of all attachment records, live or deleted).
     * A file in the folder must also be a week old: the device that wrote it lists it in the sync file only afterwards.
     * A file without a known time of change stays.
     */
    suspend fun clean(uri: String, referenced: Set<String>): Unit = clean(uri) { referenced }

    /** AT-16: [referenced] is read only once no attachment is being added, and none is added until the cleanup is done. */
    suspend fun clean(uri: String, referenced: suspend () -> Set<String>): Unit = lock.withLock { cleanKeys(uri, referenced()) }

    private suspend fun cleanKeys(uri: String, referenced: Set<String>) {
        val limit = clock.now().minus(GRACE)
        folder.list(uri)?.forEach { (key, changed) ->
            if (key !in referenced && changed != null && changed.isBefore(limit)) folder.delete(uri, key)
        }
        files.keys().filter { it !in referenced }.forEach { files.delete(it) }
    }

    suspend fun status(live: Collection<Attachment>, since: Instant? = null): AttachmentStatus {
        val local = files.keys()
        val keys = live.map { it.fileKey }.toSet()
        val automatic = live.filter { inPeriod(it, since) }.map { it.fileKey }.toSet()
        return AttachmentStatus(
            count = live.size,
            bytes = files.totalBytes(),
            toLoad = automatic.count { it !in local },
            onRequest = (keys - automatic).count { it !in local },
            damaged = files.damagedKeys().count { it in keys },
        )
    }

    companion object {
        /** A file in the folder that no record refers to is removed only after this time (AT-08). */
        val GRACE: Duration = Duration.ofDays(7)
    }
}
