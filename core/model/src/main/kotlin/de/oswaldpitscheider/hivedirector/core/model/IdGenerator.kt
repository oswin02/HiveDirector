package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** Creates the fixed UUID of a new record. */
fun interface IdGenerator {
    fun newId(): UUID
}
