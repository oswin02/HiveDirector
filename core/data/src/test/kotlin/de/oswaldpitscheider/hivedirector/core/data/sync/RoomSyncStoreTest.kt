package de.oswaldpitscheider.hivedirector.core.data.sync

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomSyncStoreTest : DatabaseTest() {

    private val store by lazy { RoomSyncStore(db) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    @Test
    fun `a change made on this device during a sync is kept and synced next time`() = runTest {
        val linde = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value
        val read = store.read()

        colonies.update(linde.meta.id, ColonyInput("Linde neu"))
        store.save(read.items, read.versions, purgeBefore = now.minusSeconds(1))

        assertEquals("Linde neu", colonies.observe(linde.meta.id).first()!!.name)
        assertEquals(1, store.observeUnsynced().first())
    }
}
