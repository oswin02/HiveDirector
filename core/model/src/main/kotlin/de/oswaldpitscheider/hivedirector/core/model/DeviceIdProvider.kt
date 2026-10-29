package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** The random device ID created on first launch; written to `updatedBy` on every change. */
fun interface DeviceIdProvider {
    suspend fun deviceId(): UUID
}
