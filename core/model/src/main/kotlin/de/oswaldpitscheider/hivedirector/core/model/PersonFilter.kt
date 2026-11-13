package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** TT-04, VL-06: whose hours or trips a list shows. */
sealed interface PersonFilter {
    /** The records of this device's person; everything while the device has none. */
    data object Mine : PersonFilter

    data object All : PersonFilter

    data class One(val person: UUID) : PersonFilter

    /** Whether a record of [person] is shown on a device whose person is [me]. */
    fun shows(person: UUID, me: UUID?): Boolean = when (this) {
        All -> true
        is One -> person == this.person
        Mine -> me == null || person == me
    }
}
