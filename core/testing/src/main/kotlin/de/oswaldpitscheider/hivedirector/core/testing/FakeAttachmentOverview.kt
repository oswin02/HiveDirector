package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentOverview
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAttachmentOverview : AttachmentOverview {
    override val status = MutableStateFlow(AttachmentStatus.NONE)
}
