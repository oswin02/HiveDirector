package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.util.UUID

private val LATITUDE_RANGE = -90.0..90.0
private val LONGITUDE_RANGE = -180.0..180.0

/** Raw form values of an [Apiary]. */
data class ApiaryInput(
    val name: String? = null,
    val locationText: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val notes: String? = null,
    val contactId: UUID? = null,
) {
    fun toEntity(meta: RecordMeta): Validated<Apiary> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((latitude == null) == (longitude == null), ValidationError.COORDINATES_INCOMPLETE) // HM-02
        check(latitude == null || latitude in LATITUDE_RANGE, ValidationError.LATITUDE_OUT_OF_RANGE) // HM-04
        check(longitude == null || longitude in LONGITUDE_RANGE, ValidationError.LONGITUDE_OUT_OF_RANGE) // HM-04
        thenBuild {
            Apiary(
                meta = meta,
                name = name.value,
                locationText = normalizeText(locationText),
                latitude = latitude,
                longitude = longitude,
                notes = normalizeText(notes),
                contactId = contactId,
            )
        }
    }
}
