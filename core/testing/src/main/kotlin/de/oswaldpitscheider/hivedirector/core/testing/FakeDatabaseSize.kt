package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.DatabaseSize

class FakeDatabaseSize(var size: Long = 0) : DatabaseSize {
    override fun bytes() = size
}
