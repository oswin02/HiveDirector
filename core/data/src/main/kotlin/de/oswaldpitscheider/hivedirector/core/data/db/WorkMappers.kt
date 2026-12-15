package de.oswaldpitscheider.hivedirector.core.data.db

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Vehicle

// Domain record ↔ table row. syncedVersion is device-local and exists only in the row.

fun Vehicle.toEntity(syncedVersion: Int?) = VehicleEntity(meta.toColumns(syncedVersion), name, plate, active)

fun VehicleEntity.toDomain() = Vehicle(meta.toDomain(), name, plate, active)

fun TimeEntry.toEntity(syncedVersion: Int?) =
    TimeEntryEntity(meta.toColumns(syncedVersion), personId, date, durationMinutes, activity.code, apiaryId, colonyId, notes, createdBy)

fun TimeEntryEntity.toDomain() =
    TimeEntry(meta.toDomain(), personId, date, durationMinutes, checkNotNull(ActivityType.fromCode(activity)), apiaryId, colonyId, notes, createdBy)

fun Trip.toEntity(syncedVersion: Int?) =
    TripEntity(meta.toColumns(syncedVersion), personId, vehicleId, date, distanceKm, startKm, endKm, fromApiaryId, fromText, toApiaryId, toText, purpose, createdBy, fromHome, toHome)

fun TripEntity.toDomain() =
    Trip(meta.toDomain(), personId, vehicleId, date, distanceKm, startKm, endKm, fromApiaryId, fromText, toApiaryId, toText, purpose, createdBy, fromHome, toHome)

fun Person.toEntity(syncedVersion: Int?) = PersonEntity(meta.toColumns(syncedVersion), name, active)

fun PersonEntity.toDomain() = Person(meta.toDomain(), name, active)
