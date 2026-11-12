package de.oswaldpitscheider.hivedirector.feature.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentOverview
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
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
)

/** The sync screen: folder, last sync, state and notices (SY-01, SY-02, SY-12, SY-13, SY-20). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SyncViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val service: SyncService,
    private val folder: SyncFolder,
    private val permissions: FolderPermissions,
    attachments: AttachmentOverview,
) : ViewModel() {

    private val chosenFolder = settings.syncFolder.mapLatest { uri -> uri to uri?.let { folder.displayName(it) } }

    // Eagerly, so a sync that ends while the screen is open shows at once.
    val state: StateFlow<SyncScreenState> = combine(
        chosenFolder,
        settings.lastSuccessfulSync,
        service.status,
        settings.syncNotices,
        attachments.status,
    ) { (uri, name), lastSync, status, notices, attachmentStatus ->
        SyncScreenState(
            loading = false,
            folderUri = uri,
            folderName = name,
            lastSync = lastSync,
            // An error of a folder that is no longer chosen does not matter any more.
            status = if (uri == null) SyncStatus.Idle else status,
            notices = notices.notices,
            attachments = attachmentStatus,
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
