package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import java.time.LocalDate
import java.util.UUID

// One table per synced record type. No foreign keys (ADR 0017); reference columns are indexed.
// Enums are stored by their stable code, weights in grams, scales as numbers.

/** Since version 11 (VL-01): a vehicle of the operation. */
@Entity(tableName = "vehicle", primaryKeys = ["id"])
data class VehicleEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val plate: String?,
    val active: Boolean,
)

/** Since version 11 (TT-01): the working time of a person. */
@Entity(tableName = "time_entry", primaryKeys = ["id"], indices = [Index("personId"), Index("date")])
data class TimeEntryEntity(
    @Embedded val meta: MetaColumns,
    val personId: UUID,
    val date: LocalDate,
    val durationMinutes: Int,
    /** The code of the activity. */
    val activity: String,
    val apiaryId: UUID?,
    val colonyId: UUID?,
    val notes: String?,
    /** Since version 25 (TT-06). */
    val createdBy: UUID?,
)

/** Since version 11 (VL-02): a trip with a vehicle. */
@Entity(tableName = "trip", primaryKeys = ["id"], indices = [Index("personId"), Index("vehicleId"), Index("date")])
data class TripEntity(
    @Embedded val meta: MetaColumns,
    val personId: UUID,
    val vehicleId: UUID,
    val date: LocalDate,
    val distanceKm: Int,
    val startKm: Int?,
    val endKm: Int?,
    val fromApiaryId: UUID?,
    val fromText: String?,
    val toApiaryId: UUID?,
    val toText: String?,
    val purpose: String?,
    /** Since version 25 (VL-07). */
    val createdBy: UUID?,
    /** Since version 29 (VL-10). */
    @ColumnInfo(defaultValue = "0")
    val fromHome: Boolean,
    @ColumnInfo(defaultValue = "0")
    val toHome: Boolean,
)

/** Since version 3 (WA-01). */
@Entity(tableName = "person", primaryKeys = ["id"])
data class PersonEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val active: Boolean,
)
