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
import javax.inject.Inject

/** The files next to the sync file, as in docs/04-architecture/sync-format.md ("Format 9"). */
class AttachmentSync @Inject constructor(
    private val files: AttachmentFiles,
    private val folder: AttachmentFolder,
    private val clock: Clock,
    private val log: ErrorLog,
) {
    /** AT-04: writes the files the folder lacks, before the sync file lists them. False when the folder is lost (SY-06). */
    suspend fun push(uri: String, live: Collection<Attachment>): Boolean {
        val inFolder = folder.list(uri)?.keys ?: return false
        val local = files.keys()
        live.map { it.fileKey }.distinct().filter { it in local && it !in inFolder }.forEach { key ->
            val bytes = files.read(key) ?: return@forEach
            if (!folder.write(uri, key, bytes)) return false
        }
        return true
    }

    /**
     * AT-05, AT-06: loads the files this device lacks and checks their hash. Returns how many are still missing; a file that
     * is not there yet, or not delivered, is tried again in the next run and is no error.
     */
    suspend fun pull(uri: String, live: Collection<Attachment>): Int {
        val inFolder = folder.list(uri)?.keys ?: return live.map { it.fileKey }.distinct().count { it !in files.keys() }
        val local = files.keys()
        var missing = 0
        live.distinctBy { it.fileKey }.filter { it.fileKey !in local }.forEach { attachment ->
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

    /**
     * AT-08: removes files no record refers to ([referenced] holds the keys of all attachment records, live or deleted).
     * A file in the folder must also be a week old: the device that wrote it lists it in the sync file only afterwards.
     * A file without a known time of change stays.
     */
    suspend fun clean(uri: String, referenced: Set<String>) {
        val limit = clock.now().minus(GRACE)
        folder.list(uri)?.forEach { (key, changed) ->
            if (key !in referenced && changed != null && changed.isBefore(limit)) folder.delete(uri, key)
        }
        files.keys().filter { it !in referenced }.forEach { files.delete(it) }
    }

    suspend fun status(live: Collection<Attachment>): AttachmentStatus {
        val local = files.keys()
        val keys = live.map { it.fileKey }.toSet()
        return AttachmentStatus(
            count = live.size,
            bytes = files.totalBytes(),
            toLoad = keys.count { it !in local },
            damaged = files.damagedKeys().count { it in keys },
        )
    }

    companion object {
        /** A file in the folder that no record refers to is removed only after this time (AT-08). */
        val GRACE: Duration = Duration.ofDays(7)
    }
}
