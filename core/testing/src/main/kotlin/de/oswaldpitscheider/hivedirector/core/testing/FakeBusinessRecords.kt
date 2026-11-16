package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.BusinessRecords

/** Counts how often the business data was removed (BU-14). */
class FakeBusinessRecords : BusinessRecords {
    var removed = 0

    override suspend fun removeAll() {
        removed++
    }
}
