package de.oswaldpitscheider.hivedirector.core.data.sync

import de.oswaldpitscheider.hivedirector.core.data.repository.RoomAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentOverview
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import javax.inject.Inject

/** AT-10: the status is renewed when attachments change and when a sync starts or ends (files arrive during a sync). */
class RoomAttachmentOverview @Inject constructor(
    attachments: RoomAttachmentRepository,
    sync: AttachmentSync,
    service: SyncService,
    private val settings: de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository,
    private val clock: de.oswaldpitscheider.hivedirector.core.model.Clock,
) : AttachmentOverview {
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override val status: Flow<AttachmentStatus> =
        combine(attachments.observeAllLive(), service.status, settings.attachmentLoadPeriod) { live, _, period -> live to period }
            .mapLatest { (live, period) -> sync.status(live, period.since(clock.now(), java.time.ZoneId.systemDefault())) }
            .distinctUntilChanged()
}
