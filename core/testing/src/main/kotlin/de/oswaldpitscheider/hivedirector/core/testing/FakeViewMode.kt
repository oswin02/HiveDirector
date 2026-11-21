package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import kotlinx.coroutines.flow.MutableStateFlow

/** A view the test switches; extended unless said otherwise, so the business and breeding functions show. */
class FakeViewMode(extended: Boolean = true) : ViewMode {
    override val extended = MutableStateFlow(extended)

    override suspend fun setExtended(on: Boolean) {
        extended.value = on
    }
}
