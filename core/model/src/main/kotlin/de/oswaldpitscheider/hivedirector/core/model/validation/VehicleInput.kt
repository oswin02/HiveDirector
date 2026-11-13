package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Vehicle

/** Raw form values of a [Vehicle] (VL-01). */
data class VehicleInput(val name: String, val plate: String? = null) {
    fun toEntity(meta: RecordMeta, active: Boolean): Validated<Vehicle> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@VehicleInput.name)?.length ?: 0) <= Vehicle.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        thenBuild { Vehicle(meta = meta, name = name.value, plate = normalizeText(plate), active = active) }
    }
}
