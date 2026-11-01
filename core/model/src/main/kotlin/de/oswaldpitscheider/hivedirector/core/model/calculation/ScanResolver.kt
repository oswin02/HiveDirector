package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import java.util.UUID

/** What a scanned text leads to (QR-22–QR-25, ADR 0015, ADR 0024). */
sealed interface ScanOutcome {
    /** [printedNumber] is set when the number on the label differs from the stored one (QR-23). */
    data class OpenColony(val colonyId: UUID, val hiveId: UUID, val printedNumber: String?) : ScanOutcome

    data class OpenHive(val hiveId: UUID, val printedNumber: String?) : ScanOutcome

    data class CreateHive(val number: HiveNumber, val hiveId: UUID) : ScanOutcome

    data class NumberTaken(val number: HiveNumber, val owner: Hive) : ScanOutcome

    data object DeletedHive : ScanOutcome

    data object NotHiveDirectorCode : ScanOutcome
}

object ScanResolver {
    /**
     * [hives] are the live hives, [deletedHiveIds] the hives deleted on this device or by sync, [placements] the
     * live placements. The UUID in the code decides which hive is meant (QR-22).
     */
    fun resolve(text: String, hives: List<Hive>, deletedHiveIds: Set<UUID>, placements: List<ColonyPlacement>): ScanOutcome {
        val code = QrCode.parse(text) as? QrCode.Valid ?: return ScanOutcome.NotHiveDirectorCode
        val hive = hives.find { it.meta.id == code.hiveId }
        if (hive == null) return unknown(code, hives, deletedHiveIds)
        val printed = code.number.takeIf { it != hive.number.value }
        val open = placements.filter { it.hiveId == hive.meta.id && it.to == null && !it.meta.isDeleted }
        // ADR 0015: exactly one colony in the hive opens it; an empty hive or several colonies open the hive.
        return open.singleOrNull()?.let { ScanOutcome.OpenColony(it.colonyId, hive.meta.id, printed) }
            ?: ScanOutcome.OpenHive(hive.meta.id, printed)
    }

    /** QR-24, QR-25: a deleted hive gives a notice; an unknown one may be created unless its number is taken. */
    private fun unknown(code: QrCode.Valid, hives: List<Hive>, deletedHiveIds: Set<UUID>): ScanOutcome {
        if (code.hiveId in deletedHiveIds) return ScanOutcome.DeletedHive
        if (!HiveNumber.isValid(code.number)) return ScanOutcome.NotHiveDirectorCode
        val number = HiveNumber(code.number)
        val owner = hives.find { it.number.value.equals(number.value, ignoreCase = true) }
        return if (owner != null) ScanOutcome.NumberTaken(number, owner) else ScanOutcome.CreateHive(number, code.hiveId)
    }
}
