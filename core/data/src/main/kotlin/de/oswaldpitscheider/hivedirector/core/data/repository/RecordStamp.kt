package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

/** Who changes records, and when. Every write takes one stamp, so all records of one change share it. */
internal class RecordStamp(at: Instant, val by: UUID) {
    /** Truncated like [RecordMeta] does, so bulk updates in SQL store the same value. */
    val at: Instant = at.truncatedTo(ChronoUnit.MILLIS)

    /** The device's local date at [at]. Not `LocalDate.ofInstant`, which needs Android 14. */
    fun today(zone: ZoneId): LocalDate = at.atZone(zone).toLocalDate()

    /** [id] is given for a record whose UUID comes from outside, e.g. a label printed in advance (QR-25). */
    fun newMeta(ids: IdGenerator, id: UUID? = null): RecordMeta = RecordMeta.create(id ?: ids.newId(), at, by)

    fun touch(meta: RecordMeta): RecordMeta = meta.touch(at, by)

    fun delete(meta: RecordMeta): RecordMeta = meta.delete(at, by)
}

internal suspend fun stamp(clock: Clock, devices: DeviceIdProvider) = RecordStamp(clock.now(), devices.deviceId())
