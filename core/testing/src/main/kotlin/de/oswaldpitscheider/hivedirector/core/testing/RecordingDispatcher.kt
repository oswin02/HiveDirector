package de.oswaldpitscheider.hivedirector.core.testing

import kotlinx.coroutines.CoroutineDispatcher
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.CoroutineContext

/**
 * Runs dispatched work at once on the calling thread and counts it, to prove that something runs on the
 * dispatcher given for computations (LO-01) while tests stay synchronous.
 */
class RecordingDispatcher : CoroutineDispatcher() {
    private val count = AtomicInteger()
    val dispatched: Int get() = count.get()

    override fun isDispatchNeeded(context: CoroutineContext): Boolean = true

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        count.incrementAndGet()
        block.run()
    }
}
