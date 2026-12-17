package de.oswaldpitscheider.hivedirector.core.data.sync

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.FolderRead
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncChecks
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncDecodeResult
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncAbsence
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncError
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFile
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFileCodec
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncedFile
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncMerge
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncTrigger
import de.oswaldpitscheider.hivedirector.core.model.sync.YearSplit
import de.oswaldpitscheider.hivedirector.core.model.sync.asInFile
import de.oswaldpitscheider.hivedirector.core.model.withMeta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

/** One sync run as in docs/04-architecture/sync-format.md ("A Sync Run"), one at a time. */
@Singleton
class SyncRunner @Inject constructor(
    private val store: RoomSyncStore,
    private val folder: SyncFolder,
    private val settings: SettingsRepository,
    private val clock: Clock,
    private val devices: DeviceIdProvider,
    private val log: ErrorLog,
    private val attachments: AttachmentSync,
) : SyncService {
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    override val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private val _folderStates = MutableStateFlow<Map<SyncArea, SyncStatus>>(emptyMap())
    override val folderStates: StateFlow<Map<SyncArea, SyncStatus>> = _folderStates.asStateFlow()

    // Conflated: requests during a run collapse into exactly one more run (SY-05).
    private val requests = Channel<Unit>(Channel.CONFLATED)

    override fun requestSync() {
        requests.trySend(Unit)
    }

    // SY-34: set by the user's request, used by the next run of the beekeeping folder.
    @Volatile
    private var rebuild = false

    override fun rebuildDamagedFile() {
        rebuild = true
        requestSync()
    }

    // SY-05, BU-18: one run at a time, and no run while the records of a folder are removed.
    private val lock = Mutex()

    override suspend fun <T> exclusive(block: suspend () -> T): T = lock.withLock { block() }

    /** Runs requested syncs, and starts one after local changes (SY-04). Call once, from the application. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            for (request in requests) {
                // SY-32: an error outside the run of a folder must not end the loop, or the app.
                try {
                    syncOnce()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    log.error(ErrorArea.SYNC, e)
                    _status.value = SyncStatus.Failed(SyncError.INTERRUPTED)
                }
            }
        }
        scope.launch { SyncTrigger.afterLocalChanges(store.observeUnsynced()).collect { requestSync() } }
    }

    /**
     * One sync run: the beekeeping folder, the business folder (BU-10) and then every connected person folder, each with
     * its own file (BU-04). A folder that fails does not stop the others (BU-06). Returns the state it ends in: the first
     * failure, else idle.
     */
    suspend fun syncOnce(): SyncStatus = lock.withLock { syncAll() }

    private suspend fun syncAll(): SyncStatus {
        val targets = buildList {
            settings.syncFolder.first()?.let { add(SyncArea.Bees to it) }
            settings.businessFolder.first()?.let { add(SyncArea.Business to it) }
            settings.personFolders.first().entries.sortedBy { it.key.toString() }.forEach { (person, uri) -> add(SyncArea.Person(person) to uri) }
        }
        if (targets.isEmpty()) return SyncStatus.Idle.also { _status.value = it; _folderStates.value = emptyMap() }
        _status.value = SyncStatus.Running
        log.step(Steps.SYNC_STARTED)
        val outcomes = targets.map { (area, uri) -> area to guarded(area, uri) }
        // SY-20: the notices of all folders together; a run that stopped early or failed leaves the earlier notices.
        val fresh = outcomes.filter { it.second.notices != null }
        if (fresh.isNotEmpty()) {
            val kept = if (outcomes.first().let { it.first == SyncArea.Bees && it.second.notices == null }) settings.syncNotices.first().notices else emptyList()
            val all = kept + fresh.flatMap { it.second.notices.orEmpty() }
            settings.setSyncNotices(SyncNotices(all, unread = all.isNotEmpty()))
        }
        _folderStates.value = outcomes.associate { (area, outcome) -> area to outcome.status }
        val end = outcomes.map { it.second.status }.firstOrNull { it is SyncStatus.Failed } ?: SyncStatus.Idle
        log.step(Steps.syncEnded(end.describe()))
        _status.value = end
        return end
    }

    /** What one folder's run ended in; [notices] is null when the run left the notices of the last sync alone. */
    private data class Outcome(val status: SyncStatus, val notices: List<SyncNotice>? = null)

    /** Why [result] of reading a file cannot be merged; the log gets a problem that starts with [file]. */
    private fun refusal(file: String, result: SyncDecodeResult): SyncError = when (result) {
        is SyncDecodeResult.Damaged -> {
            log.problem(ErrorArea.SYNC, "$file damaged: ${result.reason}")
            SyncError.FILE_DAMAGED
        }
        is SyncDecodeResult.TooNew -> {
            log.problem(ErrorArea.SYNC, "$file needs a newer app: format version ${result.formatVersion}")
            SyncError.UPDATE_NEEDED
        }
        is SyncDecodeResult.Ok -> error("A readable file is not refused")
    }

    /** SY-32: an unexpected error ends the run of this folder only; nothing it saved counts as synced (SY-30). */
    private suspend fun guarded(area: SyncArea, uri: String): Outcome = try {
        run(area, uri)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.error(ErrorArea.SYNC, e)
        Outcome(SyncStatus.Failed(SyncError.INTERRUPTED))
    }

    private suspend fun run(area: SyncArea, uri: String): Outcome {
        // 1.-2. Read and check the file. Local data stays untouched until it is known to be usable.
        val read = folder.read(uri, area)
        val now = clock.now()
        // ADR 0039: the file this device left behind, nothing changed here, and its last sync in it is recent.
        // Remembered for the beekeeping file only; the small files of the persons are read and compared every time.
        val fingerprint = (read as? FolderRead.Content)?.takeIf { area == SyncArea.Bees }?.let { SyncedFile.fingerprint(it.text) }
        val last = if (area == SyncArea.Bees) settings.lastSyncedFile.first() else null
        // SY-26: the conflict copies in the folder; one that is new or was changed since it was merged ends the shortcut.
        val copies = if (area == SyncArea.Bees && read !is FolderRead.Lost) folder.conflictCopies(uri) ?: return Outcome(folderLost()) else emptyList()
        val newCopies = copies.filter { last?.copyStamps?.get(it.name) != it.stamp && last?.skippedCopies?.get(it.name) != SyncedFile.skipKey(it.stamp) }
        if (fingerprint != null && last != null && last.fingerprint == fingerprint && newCopies.isEmpty() &&
            !last.lastSyncAt.isBefore(now.minus(LAST_SYNC_REFRESH)) && store.unsyncedCount(area) == 0
        ) {
            loadMissingFiles(uri)
            settings.setLastSuccessfulSync(now)
            return Outcome(SyncStatus.Idle)
        }
        // SY-34: on the user's request a damaged beekeeping file is replaced as if there were none; the request is used once.
        val rebuilding = area == SyncArea.Bees && rebuild
        if (area == SyncArea.Bees) rebuild = false
        val remote = when (read) {
            FolderRead.Lost -> return Outcome(folderLost())
            FolderRead.TooLarge -> if (rebuilding) SyncFile.EMPTY.copy(area = area) else return Outcome(SyncStatus.Failed(tooLarge("Sync file")))
            FolderRead.Missing -> SyncFile.EMPTY.copy(area = area)
            is FolderRead.Content -> when (val decoded = SyncFileCodec.decode(read.text, area)) {
                is SyncDecodeResult.Ok -> decoded.file
                is SyncDecodeResult.Damaged -> if (rebuilding) SyncFile.EMPTY.copy(area = area) else return Outcome(SyncStatus.Failed(refusal("Sync file", decoded)))
                is SyncDecodeResult.TooNew -> return Outcome(SyncStatus.Failed(refusal("Sync file", decoded)))
            }
        }
        val device = devices.deviceId()
        val cutoff = now.minus(TOMBSTONE_LIFETIME)
        // SY-35: this device was away longer than the tombstones live, so every year file is read.
        val longAway = remote.devices[device]?.isBefore(cutoff) == true

        // SY-22 to SY-24, SY-39: the year files whose fingerprint or stamp differs from the one seen at the last sync are read too.
        val seen = if (longAway) emptyMap() else last?.yearHashes.orEmpty()
        val yearSources = mutableListOf<List<SyncItem>>()
        val missingYears = mutableSetOf<Int>()
        val yearStamps = mutableMapOf<Int, String>()
        if (area == SyncArea.Bees) {
            for ((year, listed) in remote.yearFiles) {
                val yearArea = SyncArea.BeesYear(year)
                if (seen[year] == listed) {
                    val stamp = folder.stamp(uri, yearArea)
                    if (stamp != null && stamp == last?.yearStamps?.get(year)) {
                        yearStamps[year] = stamp
                        continue
                    }
                }
                when (val yearRead = folder.read(uri, yearArea)) {
                    FolderRead.Lost -> return Outcome(folderLost())
                    FolderRead.TooLarge -> return Outcome(SyncStatus.Failed(tooLarge("Sync file")))
                    FolderRead.Missing -> missingYears += year
                    is FolderRead.Content -> when (val decoded = SyncFileCodec.decode(yearRead.text, yearArea)) {
                        is SyncDecodeResult.Ok -> yearSources += decoded.file.items
                        else -> return Outcome(SyncStatus.Failed(refusal("Sync file", decoded)))
                    }
                }
            }
        }

        // SY-26: the conflict copies are further input of the merge. One that is damaged or too new is skipped and noted.
        val copySources = mutableListOf<List<SyncItem>>()
        val mergedCopies = mutableMapOf<String, String>()
        val skippedStamps = mutableMapOf<String, String>()
        var skippedCopies = 0
        for (copy in newCopies) {
            val decoded = when (val copyRead = folder.readCopy(uri, copy.name)) {
                FolderRead.Lost -> return Outcome(folderLost())
                FolderRead.Missing -> continue
                FolderRead.TooLarge -> SyncDecodeResult.Damaged("too large")
                is FolderRead.Content -> SyncFileCodec.decode(copyRead.text, SyncArea.Bees)
            }
            when (decoded) {
                is SyncDecodeResult.Ok -> { copySources += decoded.file.items; mergedCopies[copy.name] = copy.stamp }
                else -> {
                    skippedCopies++
                    skippedStamps[copy.name] = SyncedFile.skipKey(copy.stamp)
                    refusal("Conflict copy", decoded)
                }
            }
        }
        // What this device knows to be merged: the copies still in the folder that were merged before or just now.
        // SY-28: a skipped copy is remembered as seen, so an unchanged one is not read again.
        val skipped = copies.mapNotNull { copy -> (skippedStamps[copy.name] ?: last?.skippedCopies?.get(copy.name)?.takeIf { it == SyncedFile.skipKey(copy.stamp) })?.let { copy.name to it } }.toMap()
        val copyStamps = copies.mapNotNull { copy -> (mergedCopies[copy.name] ?: last?.copyStamps?.get(copy.name)?.takeIf { it == copy.stamp })?.let { copy.name to it } }.toMap()

        // 3.-5. Merge, then save locally and drop old tombstones in one transaction.
        val local = store.read(area)
        // SY-31: the files read are reduced to one record per id first, as if each were a device of its own.
        val remoteItems = SyncMerge.combine(listOf(remote.items) + yearSources + copySources)
        // SY-36: a deletion dated before the cutoff by a wrong clock gets the time of this run.
        val localItems = SyncAbsence.redateOldDeletions(local.items, local.base, cutoff, now)
        val merged = SyncMerge.merge(localItems, remoteItems, local.base)
        // SY-35: what was deleted and cleaned up elsewhere while this device was away goes here too.
        val gone = if (longAway && missingYears.isEmpty()) SyncAbsence.cleanedUpElsewhere(localItems, local.base, remoteItems.map { it.meta.id }.toSet()) else emptySet()
        val result = merged.items.filterNot { it.meta.id in gone }
        val kept = result.filterNot { item -> item.meta.deletedAt?.isBefore(cutoff) == true }
        val removed = localItems.filter { it.meta.id in gone }.mapNotNull { it as? SyncItem.Live }
            .map { SyncItem.Live(it.record.withMeta(it.meta.copy(version = it.meta.version + 1, deletedAt = cutoff.minusMillis(1)))) }
        // SY-30, ADR 0125: only what the files read hold as merged counts as synced now; the rest once the file is written.
        val inFiles = (remote.items + yearSources.flatten()).toSet()
        val pending = store.save(kept + removed, local, cutoff) { it.asInFile() in inFiles }

        // Format 9: the files of the attachments go to the folder before the sync file lists them (AT-04); the receipts of
        // bookings go to the business folder (BU-11).
        val live = kept.mapNotNull { (it as? SyncItem.Live)?.record as? Attachment }
        val withFiles = area == SyncArea.Bees || area == SyncArea.Business
        if (withFiles && !attachments.push(uri, live)) return Outcome(folderLost())

        // 6.-7. Write the file and read it back, unless it holds these records already (LO-02).
        val inFile = kept.map { it.asInFile() }
        // SY-22: only the beekeeping file is split; the year files are written first, because the main file lists their fingerprints.
        val split = if (area == SyncArea.Bees) YearSplit.split(inFile, now.atOffset(ZoneOffset.UTC).toLocalDate()) else YearSplit.Split(inFile, emptyMap())
        val yearFiles = sortedMapOf<Int, String>()
        var yearWritten = false
        for (year in (split.years.keys + remote.yearFiles.keys).sorted()) {
            val yearArea = SyncArea.BeesYear(year)
            // No writer and no time in a year file: the same records give the same text, so an unchanged file is not written (SY-24).
            val text = SyncFileCodec.encode(SyncFile(null, null, emptyMap(), split.years[year].orEmpty(), yearArea))
            val hash = Sha256.hex(text.encodeToByteArray())
            yearFiles[year] = hash
            if (hash == remote.yearFiles[year] && year !in missingYears) continue
            if (split.years[year].isNullOrEmpty() && year in missingYears) { yearFiles.remove(year); continue }
            if (!folder.write(uri, text, yearArea)) return Outcome(folderLost())
            yearWritten = true
        }
        val lastSyncInFile = remote.devices[device]
        val upToDate = lastSyncInFile != null && !lastSyncInFile.isBefore(now.minus(LAST_SYNC_REFRESH)) &&
            split.main.size == remote.items.size && split.main.toSet() == remote.items.toSet() && yearFiles == remote.yearFiles && !yearWritten
        // SY-38: devices away for more than twice the tombstone lifetime leave the list.
        val deviceList = SyncAbsence.keptDevices(remote.devices, now.minus(DEVICE_LIFETIME)) + (device to now)
        val written = if (upToDate) null else SyncFileCodec.encode(SyncFile(now, device, deviceList, split.main, area, yearFiles))
        val verified = written == null || write(uri, written, area) ?: return Outcome(folderLost())
        // 8. SY-30: the file holds them now.
        store.markSynced(pending)

        val notices = buildList {
            if (longAway) add(SyncNotice.LongTimeNoSync)
            if (SyncAbsence.clockBehind(remote.devices, now, CLOCK_TOLERANCE)) add(SyncNotice.ClockWrong)
            if (mergedCopies.isNotEmpty()) add(SyncNotice.ConflictCopiesMerged(mergedCopies.size))
            if (skippedCopies > 0) add(SyncNotice.ConflictCopiesSkipped(skippedCopies))
            addAll(merged.notices)
            addAll(SyncChecks.check(kept))
            if (!verified) add(SyncNotice.VerifyFailed)
        }
        // 9. Remember the file now in the folder; one that read back differently is not trusted.
        if (area == SyncArea.Bees) {
            // SY-39: the stamps of the year files read or written in this run are taken now.
            for (year in yearFiles.keys - yearStamps.keys) folder.stamp(uri, SyncArea.BeesYear(year))?.let { yearStamps[year] = it }
            val stamps = yearStamps.filterKeys { it in yearFiles }
            settings.setLastSyncedFile(
                when {
                    !verified -> null
                    written != null -> SyncedFile(SyncedFile.fingerprint(written), now, yearFiles, copyStamps, skipped, stamps)
                    else -> fingerprint?.let { SyncedFile(it, lastSyncInFile!!, yearFiles, copyStamps, skipped, stamps) }
                },
            )
        }
        settings.setLastSuccessfulSync(now)
        if (area == SyncArea.Business) settings.setLastBusinessSync(now)
        // Format 9: load the files this device lacks, then remove the ones nobody refers to (AT-05, AT-08). Neither fails the sync.
        if (withFiles) {
            attachments.pull(uri, live, loadSince())
            attachments.clean(uri) { store.attachmentKeys() }
        }
        return Outcome(SyncStatus.Idle, notices)
    }

    /** AT-13: attachments changed before this time are not loaded by a sync; null loads all. */
    private suspend fun loadSince() = settings.attachmentLoadPeriod.first().since(clock.now(), java.time.ZoneId.systemDefault())

    override suspend fun loadsOnRequest(attachment: Attachment): Boolean {
        val since = loadSince() ?: return false
        return attachment.meta.updatedAt.isBefore(since)
    }

    override suspend fun loadAttachment(attachment: Attachment): Boolean {
        val uri = (if (attachment.bookingId != null) settings.businessFolder else settings.syncFolder).first() ?: return false
        return attachments.load(uri, attachment)
    }

    /** A run that finds nothing to merge still retries the files that were not delivered before (AT-05). */
    private suspend fun loadMissingFiles(uri: String) {
        val live = store.liveAttachments().filter { it.bookingId == null }
        if (live.isNotEmpty() && attachments.status(live, loadSince()).toLoad > 0) attachments.pull(uri, live, loadSince())
    }

    /** Writes the file and reads it back; null when the folder cannot be written, else whether it reads back the same. */
    private suspend fun write(uri: String, text: String, area: SyncArea): Boolean? {
        if (!folder.write(uri, text, area)) return null
        val verified = (folder.read(uri, area) as? FolderRead.Content)?.text == text
        if (!verified) log.problem(ErrorArea.SYNC, "Sync file read back differs from what was written")
        return verified
    }

    /** SY-37: a file too large to be a sync file counts as damaged. */
    private fun tooLarge(file: String): SyncError {
        log.problem(ErrorArea.SYNC, "$file damaged: too large")
        return SyncError.FILE_DAMAGED
    }

    /** ER-03: the folder's own exceptions are logged by the folder; this logs that the sync stopped there. */
    private fun folderLost(): SyncStatus {
        log.problem(ErrorArea.SYNC_FOLDER, "Sync folder not reachable")
        return SyncStatus.Failed(SyncError.CONNECTION_LOST)
    }

    /** ER-08: the result in the trail, in English like the report. */
    private fun SyncStatus.describe(): String = when (this) {
        is SyncStatus.Failed -> error.name.lowercase().replace('_', ' ')
        SyncStatus.Idle, SyncStatus.Running -> "ok"
    }

    companion object {
        /** Tombstones are removed this long after their deletion; a device this long away is warned (SY-11). */
        val TOMBSTONE_LIFETIME: Duration = Duration.ofDays(180)

        /** SY-38: a device whose last sync is older leaves the device list. */
        val DEVICE_LIFETIME: Duration = TOMBSTONE_LIFETIME.multipliedBy(2)

        /** SY-36: a clock this far behind the latest sync in the file gives a notice. */
        val CLOCK_TOLERANCE: Duration = Duration.ofDays(1)

        /** An unchanged file is written again when this device's last sync in it is older (LO-02, SY-11). */
        val LAST_SYNC_REFRESH: Duration = Duration.ofDays(1)
    }
}
