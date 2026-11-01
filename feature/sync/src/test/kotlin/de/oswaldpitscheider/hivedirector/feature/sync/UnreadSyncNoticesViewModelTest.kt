package de.oswaldpitscheider.hivedirector.feature.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class UnreadSyncNoticesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val settings = FakeSettingsRepository()
    private val viewModel by lazy { UnreadSyncNoticesViewModel(settings) }

    @Test
    fun `SY-20 the dot shows while there are unread notices`() {
        assertEquals(false, viewModel.unread.value)

        settings.syncNotices.value = SyncNotices(listOf(SyncNotice.LongTimeNoSync), unread = true)
        assertEquals(true, viewModel.unread.value)

        settings.syncNotices.value = SyncNotices(listOf(SyncNotice.LongTimeNoSync), unread = false)
        assertEquals(false, viewModel.unread.value)
    }
}
