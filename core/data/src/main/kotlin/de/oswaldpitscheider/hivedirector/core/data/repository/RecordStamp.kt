package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.Instant
import java.util.UUID

/** Who changes records, and when. Every write takes one stamp, so all records of one change share it. */
internal class RecordStamp(val at: Instant, val by: UUID) {
    fun newMeta(ids: IdGenerator): RecordMeta = RecordMeta.create(ids.newId(), at, by)

    fun touch(meta: RecordMeta): RecordMeta = meta.touch(at, by)

    fun delete(meta: RecordMeta): RecordMeta = meta.delete(at, by)
}

internal suspend fun stamp(clock: Clock, devices: DeviceIdProvider) = RecordStamp(clock.now(), devices.deviceId())
