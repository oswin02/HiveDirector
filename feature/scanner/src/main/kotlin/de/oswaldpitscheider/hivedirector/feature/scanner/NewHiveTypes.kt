package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput

/** QR-39: the type a label printed in advance carries; an own type this device does not know preselects none. */
internal fun preselectedType(text: String, choices: List<HiveTypeChoice>): HiveTypeChoice =
    when (val hint = (QrCode.parse(text) as? QrCode.Valid)?.type) {
        is QrCode.TypeHint.Predefined -> HiveTypeChoice.Predefined(hint.type)
        is QrCode.TypeHint.Own -> choices.firstOrNull { it is HiveTypeChoice.Own && it.id == hint.id } ?: HiveTypeChoice.None
        null -> HiveTypeChoice.None
    }

/** The hive of the offer, with its type (QR-25, QR-39). */
internal fun NewHiveForm.toInput() = HiveInput(
    number = number,
    name = name,
    apiaryId = apiaryId,
    type = (type as? HiveTypeChoice.Predefined)?.type,
    ownTypeId = (type as? HiveTypeChoice.Own)?.id,
)
