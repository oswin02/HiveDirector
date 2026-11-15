package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

private val CELSIUS = 20..100

/** Raw form values of a [HarvestLiquefaction] (HQ-09): the temperatures as typed, whole degrees. */
data class HarvestLiquefactionInput(
    val batchId: UUID,
    val date: LocalDate,
    val honeyCelsius: String = "",
    val device: String? = null,
    val deviceCelsius: String = "",
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<HarvestLiquefaction> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        val honey = whole(honeyCelsius)
        check(honey != null && honey in CELSIUS, ValidationError.TEMPERATURE_OUT_OF_RANGE)
        val deviceText = deviceCelsius.trim()
        val deviceTemp = whole(deviceText)
        check(deviceText.isEmpty() || (deviceTemp != null && deviceTemp in CELSIUS), ValidationError.TEMPERATURE_OUT_OF_RANGE)
        thenBuild {
            HarvestLiquefaction(
                meta = meta,
                batchId = batchId,
                date = date,
                honeyCelsius = honey!!,
                device = normalizeText(device),
                deviceCelsius = deviceTemp,
                notes = normalizeText(notes),
            )
        }
    }
}

private fun whole(text: String): Int? = (parseWholeNumber(text) as? Validated.Valid)?.value
