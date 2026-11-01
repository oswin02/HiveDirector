package de.oswaldpitscheider.hivedirector.core.model.sync

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SyncTriggerTest {

    @Test
    fun `SY-04 a series of local changes starts one sync 5 seconds after the last one`() = runTest {
        val unsynced = MutableSharedFlow<Int>()
        var syncs = 0
        backgroundScope.launch { SyncTrigger.afterLocalChanges(unsynced).collect { syncs++ } }
        runCurrent()

        unsynced.emit(1)
        advanceTimeBy(3_000)
        unsynced.emit(2)
        advanceTimeBy(4_999)
        assertEquals(0, syncs)

        advanceTimeBy(2)
        assertEquals(1, syncs)
    }

    @Test
    fun `SY-04 the sync's own writes, which leave nothing unsynced, start no sync`() = runTest {
        val unsynced = MutableSharedFlow<Int>()
        var syncs = 0
        backgroundScope.launch { SyncTrigger.afterLocalChanges(unsynced).collect { syncs++ } }
        runCurrent()

        unsynced.emit(1)
        advanceTimeBy(1_000)
        unsynced.emit(0)
        advanceTimeBy(10_000)

        assertEquals(0, syncs)
    }
}
