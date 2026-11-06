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

/** Which colony a scanned hive label leads to, for the modes that scan hive after hive (HV-14, TP-21). */
sealed interface ColonyScan {
    data class Found(val hive: Hive, val colonyId: UUID) : ColonyScan

    /** No colony; the scan gives a notice. */
    sealed interface Missing : ColonyScan

    data object HiveWithoutColony : Missing

    data object DeletedHive : Missing

    /** A label printed in advance that no hive was created for yet. */
    data object UnknownLabel : Missing

    data object NotHiveDirectorCode : Missing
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

    /** The colony living in the scanned hive, or why there is none; the arguments are those of [resolve]. */
    fun colonyOf(text: String, hives: List<Hive>, deletedHiveIds: Set<UUID>, placements: List<ColonyPlacement>): ColonyScan {
        val code = QrCode.parse(text) as? QrCode.Valid ?: return ColonyScan.NotHiveDirectorCode
        val hive = hives.find { it.meta.id == code.hiveId }
            ?: return if (code.hiveId in deletedHiveIds) ColonyScan.DeletedHive else ColonyScan.UnknownLabel
        val colonyId = Placements.currentColony(hive.meta.id, placements) ?: return ColonyScan.HiveWithoutColony
        return ColonyScan.Found(hive, colonyId)
    }
}
