package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Trip
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [Trip] (VL-02, VL-03). The person is the device's person, given when saving. */
data class TripInput(
    val date: LocalDate,
    val vehicleId: UUID? = null,
    /** Whole kilometres as typed; ignored when both readings are given. */
    val distanceKm: Int? = null,
    val startKm: Int? = null,
    val endKm: Int? = null,
    val fromApiaryId: UUID? = null,
    val fromText: String? = null,
    val toApiaryId: UUID? = null,
    val toText: String? = null,
    val purpose: String? = null,
    /** VL-10 */
    val fromHome: Boolean = false,
    val toHome: Boolean = false,
) {
    fun toEntity(meta: RecordMeta, personId: UUID, today: LocalDate, createdBy: UUID? = null): Validated<Trip> = validate {
        val vehicle = required(vehicleId, ValidationError.VEHICLE_MISSING)
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check((startKm == null) == (endKm == null), ValidationError.READINGS_INCOMPLETE)
        check(startKm == null || endKm == null || endKm >= startKm, ValidationError.END_BEFORE_START)
        val distance = if (startKm != null && endKm != null) endKm - startKm else distanceKm
        // A reversed or half given pair has its own error; the distance is judged only without one.
        val readingsFine = (startKm == null) == (endKm == null) && (startKm == null || endKm == null || endKm >= startKm)
        check(!readingsFine || (distance != null && distance >= 1), ValidationError.DISTANCE_INVALID)
        thenBuild {
            Trip(
                meta = meta,
                personId = personId,
                vehicleId = vehicle.value,
                date = date,
                distanceKm = checkNotNull(distance),
                startKm = startKm,
                endKm = endKm,
                fromApiaryId = fromApiaryId.takeUnless { fromHome },
                fromText = if (fromApiaryId == null && !fromHome) normalizeText(fromText) else null,
                toApiaryId = toApiaryId.takeUnless { toHome },
                toText = if (toApiaryId == null && !toHome) normalizeText(toText) else null,
                purpose = normalizeText(purpose),
                createdBy = createdBy,
                fromHome = fromHome,
                toHome = toHome,
            )
        }
    }
}
