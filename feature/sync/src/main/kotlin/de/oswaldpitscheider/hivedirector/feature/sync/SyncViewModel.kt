package de.oswaldpitscheider.hivedirector.feature.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.DatabaseSize
import de.oswaldpitscheider.hivedirector.core.model.sync.PersonalRecords
import de.oswaldpitscheider.hivedirector.core.model.sync.BusinessRecords
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncError
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentOverview
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
import de.oswaldpitscheider.hivedirector.core.model.sync.ConflictCopies
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncedFile
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class SyncScreenState(
    val loading: Boolean = true,
    /** Null while sync is off (SY-01). */
    val folderUri: String? = null,
    /** Null when the folder cannot be reached. */
    val folderName: String? = null,
    val lastSync: Instant? = null,
    val status: SyncStatus = SyncStatus.Idle,
    val notices: List<SyncNotice> = emptyList(),
    /** AT-10 */
    val attachments: AttachmentStatus = AttachmentStatus.NONE,
    /** AT-13 */
    val attachmentLoadPeriod: AttachmentLoadPeriod = AttachmentLoadPeriod.DEFAULT,
    /** BU-04, BU-06: the connected person folders, by the person's name. */
    val personFolders: List<PersonFolderState> = emptyList(),
    /** BU-05: the active people without a folder, who can be chosen for "Connect person folder". */
    val connectablePersons: List<Person> = emptyList(),
    /** BU-05: this device has no person yet, so the screen hints at "This is me". */
    val thisIsMeMissing: Boolean = false,
    /** BU-10: the connected business folder; null while none is connected. */
    val businessFolder: BusinessFolderState? = null,
    /** SY-27: conflict copies in the folder that were merged and can be deleted. */
    val mergedCopies: Int = 0,
    /** SY-29: the database is so large that Android's backup may not carry it; the sync folder is the backup. */
    val backupNotice: Boolean = false,
)

/** What the screen state takes from the first five flows, typed instead of a list that needs casts. */
private data class SyncMain(
    val folder: Pair<String?, String?>,
    val lastSync: Instant?,
    val status: SyncStatus,
    val notices: SyncNotices,
    val attachments: Pair<AttachmentStatus, AttachmentLoadPeriod>,
)

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/** BU-18, BU-19: what a disconnection left on this phone because it is not in a folder yet. */
sealed interface DisconnectNotice {
    /** BU-18: the business folder stays connected; nothing was removed. */
    data object BusinessNotSynced : DisconnectNotice

    /** BU-19: [count] hours and trips of other persons stayed on this phone. */
    data class PersonRecordsKept(val count: Int) : DisconnectNotice
}

/** The business folder and how its last sync went (BU-10). [folderName] is null when the folder cannot be reached. */
data class BusinessFolderState(val folderName: String?, val status: SyncStatus)

/** A connected person folder and how its last sync went (BU-04, BU-06). */
data class PersonFolderState(val person: UUID, val personName: String?, val folderName: String?, val status: SyncStatus)

/** The sync screen: folder, last sync, state and notices (SY-01, SY-02, SY-12, SY-13, SY-20). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SyncViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val service: SyncService,
    private val folder: SyncFolder,
    private val permissions: FolderPermissions,
    attachments: AttachmentOverview,
    persons: PersonRepository,
    private val personalRecords: PersonalRecords,
    private val businessRecords: BusinessRecords,
    private val databaseSize: DatabaseSize,
) : ViewModel() {

    private val chosenFolder = settings.syncFolder.mapLatest { uri -> uri to uri?.let { folder.displayName(it) } }

    /** The person folders with the name of their folder; a folder that cannot be reached has none. */
    private val personFolderNames = settings.personFolders.mapLatest { folders -> folders.mapValues { (_, uri) -> folder.displayName(uri) } }

    /** BU-10: whether a business folder is connected, with the name of its folder. */
    private val businessFolderName = settings.businessFolder.mapLatest { uri -> uri?.let { it to folder.displayName(it) } }

    /** Counts again after a sync and after copies were deleted. */
    private val copiesChanged = MutableStateFlow(0)

    /** SY-27: the conflict copies in the folder that were merged and have not changed since. */
    private val mergedCopies = combine(settings.syncFolder, settings.lastSyncedFile, service.status, copiesChanged) { uri, last, _, _ -> uri to last }
        .mapLatest { (uri, last) -> uri?.let { mergedIn(it, last).size } ?: 0 }

    /** SY-29: measured again when a sync ends, because the database grows with the records the sync brings. */
    private val backupNotice = service.status.map { databaseSize.bytes() > DatabaseSize.BACKUP_NOTICE_BYTES }

    private suspend fun mergedIn(uri: String, last: SyncedFile?) = ConflictCopies.merged(folder.conflictCopies(uri).orEmpty(), last)

    private val attachmentsAndPeriod = combine(attachments.status, settings.attachmentLoadPeriod) { status, period -> status to period }

    private val sync = combine(chosenFolder, settings.lastSuccessfulSync, service.status, settings.syncNotices, attachmentsAndPeriod) { folder, lastSync, status, notices, attachments ->
        SyncMain(folder, lastSync, status, notices, attachments)
    }

    // Eagerly, so a sync that ends while the screen is open shows at once.
    /** AT-13: how far back a sync loads attachment files by itself. */
    fun setAttachmentLoadPeriod(period: AttachmentLoadPeriod) {
        viewModelScope.launch { settings.setAttachmentLoadPeriod(period) }
    }

    val state: StateFlow<SyncScreenState> = combine(
        sync,
        personFolderNames,
        service.folderStates,
        persons.observeAll(),
        combine(settings.myPerson, businessFolderName, mergedCopies, backupNotice, ::Quad),
    ) { main, folderNames, folderStates, people, (me, business, copies, notice) ->
        val (uri, name) = main.folder
        val (attachmentStatus, loadPeriod) = main.attachments
        val (lastSync, status, notices) = Triple(main.lastSync, main.status, main.notices)
        val named = people.associateBy { it.meta.id }
        SyncScreenState(
            loading = false,
            folderUri = uri,
            folderName = name,
            lastSync = lastSync,
            // An error of a folder that is no longer chosen does not matter any more.
            status = if (uri == null) SyncStatus.Idle else status,
            notices = notices.notices,
            attachments = attachmentStatus,
            attachmentLoadPeriod = loadPeriod,
            personFolders = folderNames.map { (person, folderName) ->
                PersonFolderState(person, named[person]?.name, folderName, folderStates[SyncArea.Person(person)] ?: SyncStatus.Idle)
            }.sortedBy { it.personName },
            connectablePersons = people.filter { it.active && it.meta.id !in folderNames },
            thisIsMeMissing = me == null,
            businessFolder = business?.let { (_, folderName) -> BusinessFolderState(folderName, folderStates[SyncArea.Business] ?: SyncStatus.Idle) },
            mergedCopies = copies,
            backupNotice = notice,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SyncScreenState())

    /** A folder from the system dialog (SY-02, SY-03). It replaces the old one, e.g. after "Connection lost" (SY-06). */
    fun choose(uri: String) {
        viewModelScope.launch {
            settings.syncFolder.first()?.takeIf { it != uri }?.let(permissions::release)
            permissions.persist(uri)
            settings.setSyncFolder(uri)
            service.requestSync()
        }
    }

    /** BU-04, BU-05: the folder of a person from the system dialog; a person has one folder, a new one replaces the old. */
    fun connectPersonFolder(person: UUID, uri: String) {
        viewModelScope.launch {
            settings.personFolders.first()[person]?.takeIf { it != uri }?.let(permissions::release)
            permissions.persist(uri)
            settings.connectPersonFolder(person, uri)
            service.requestSync()
        }
    }

    /**
     * BU-08: gives up the folder of a person; the records stay, on request except the ones of this device's person.
     * BU-19: the records not in a folder yet stay too, and the screen says how many.
     */
    fun disconnectPersonFolder(person: UUID, removeOthers: Boolean) {
        viewModelScope.launch {
            _disconnectNotice.value = null
            service.exclusive {
                settings.personFolders.first()[person]?.let(permissions::release)
                settings.disconnectPersonFolder(person)
                if (removeOthers) {
                    val kept = personalRecords.removeExcept(settings.myPerson.first())
                    if (kept > 0) _disconnectNotice.value = DisconnectNotice.PersonRecordsKept(kept)
                }
            }
        }
    }

    /** BU-10: the business folder from the system dialog; a new one replaces the old. */
    fun connectBusinessFolder(uri: String) {
        viewModelScope.launch {
            settings.businessFolder.first()?.takeIf { it != uri }?.let(permissions::release)
            permissions.persist(uri)
            settings.connectBusinessFolder(uri)
            service.requestSync()
        }
    }

    /**
     * BU-14: gives up the business folder and removes the business data from this phone; the folder keeps it. BU-18: while a
     * business record is not in the folder yet, nothing is removed and the folder stays connected.
     */
    fun disconnectBusinessFolder() {
        viewModelScope.launch {
            _disconnectNotice.value = null
            service.exclusive {
                if (businessRecords.removeAll()) {
                    settings.businessFolder.first()?.let(permissions::release)
                    settings.disconnectBusinessFolder()
                } else {
                    _disconnectNotice.value = DisconnectNotice.BusinessNotSynced
                }
            }
        }
    }

    private val _disconnectNotice = MutableStateFlow<DisconnectNotice?>(null)

    /** BU-18, BU-19: shown on the screen after a disconnection that left records on this phone. */
    val disconnectNotice: StateFlow<DisconnectNotice?> = _disconnectNotice.asStateFlow()

    /** SY-34: the beekeeping file is damaged (SY-07), so the screen offers to rebuild it. */
    val canRebuild: StateFlow<Boolean> = service.folderStates
        .map { it[SyncArea.Bees] == SyncStatus.Failed(SyncError.FILE_DAMAGED) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** SY-34: replaces a damaged beekeeping file with one written from this phone's records, after the confirmation. */
    fun rebuildSyncFile() = service.rebuildDamagedFile()

    /** SY-27: deletes the merged conflict copies, after the confirmation on the screen. */
    fun deleteMergedCopies() {
        viewModelScope.launch {
            val uri = settings.syncFolder.first() ?: return@launch
            val last = settings.lastSyncedFile.first()
            val gone = mutableSetOf<String>()
            for (copy in mergedIn(uri, last)) {
                when (folder.deleteCopy(uri, copy.name)) {
                    true -> gone += copy.name
                    false -> Unit
                    null -> break
                }
            }
            // The deleted copies are no longer remembered; a failed one stays and can be deleted again.
            if (last != null && gone.isNotEmpty()) settings.setLastSyncedFile(last.copy(copyStamps = last.copyStamps - gone))
            copiesChanged.value++
        }
    }

    /** SY-04: a sync started by hand. */
    fun syncNow() = service.requestSync()

    /** SY-13: sync is switched off. Local data stays. */
    fun disconnect() {
        viewModelScope.launch {
            settings.syncFolder.first()?.let(permissions::release)
            settings.setSyncFolder(null)
        }
    }

    /** SY-20: the notices stay listed but no longer count as unread. */
    fun noticesSeen() {
        viewModelScope.launch {
            val notices = settings.syncNotices.first()
            if (notices.unread) settings.setSyncNotices(notices.copy(unread = false))
        }
    }
}
