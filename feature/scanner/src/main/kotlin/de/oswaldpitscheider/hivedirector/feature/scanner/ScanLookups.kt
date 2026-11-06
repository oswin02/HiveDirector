package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyScan
import de.oswaldpitscheider.hivedirector.core.model.calculation.ScanResolver
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import kotlinx.coroutines.flow.first
import java.util.UUID

/** The hive of a hive code when it was deleted, as [ScanResolver] expects it; empty for anything else. */
internal suspend fun HiveRepository.deletedHiveOf(text: String): Set<UUID> =
    (QrCode.parse(text) as? QrCode.Valid)?.hiveId?.takeIf { isDeleted(it) }?.let(::setOf).orEmpty()

/** The current records a scanned hive label is looked up in. */
internal class ScanLookup(val hives: List<Hive>, val placements: List<ColonyPlacement>, val colony: ColonyScan)

/** The colony in the scanned hive (HV-14, TP-21), with the hives and open placements read for it. */
internal suspend fun lookUpColony(text: String, hives: HiveRepository, colonies: ColonyRepository): ScanLookup {
    val hiveList = hives.observeAll().first()
    val placements = colonies.observeOpenPlacements().first()
    return ScanLookup(hiveList, placements, ScanResolver.colonyOf(text, hiveList, hives.deletedHiveOf(text), placements))
}

/** The notice for a scan that found no colony. */
internal fun ColonyScan.Missing.notice(): ScanNotice = when (this) {
    ColonyScan.HiveWithoutColony -> ScanNotice.HiveWithoutColony
    ColonyScan.DeletedHive -> ScanNotice.DeletedHive
    ColonyScan.UnknownLabel -> ScanNotice.UnknownLabel
    ColonyScan.NotHiveDirectorCode -> ScanNotice.NotHiveDirectorCode
}
