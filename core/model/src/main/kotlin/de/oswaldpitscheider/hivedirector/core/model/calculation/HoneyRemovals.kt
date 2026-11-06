package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import java.util.UUID

/** What the hive type of a colony says about honey removals (HV-17, HV-18, HT-11, HT-12). */
object HoneyRemovals {
    /** HV-18: a colony without a hive, or in a hive without a type, can record a removal; else the type decides. */
    fun allowed(
        colonyId: UUID,
        placements: List<ColonyPlacement>,
        hives: List<Hive>,
        ownTypes: List<OwnHiveType>,
        settings: List<HiveTypeSetting>,
    ): Boolean {
        val hive = hiveOf(colonyId, placements, hives) ?: return true
        hive.type?.let { type -> return HiveTypes.removalAllowed(type, settings.firstOrNull { it.code == type }) }
        val own = hive.ownTypeId ?: return true
        return ownTypes.firstOrNull { it.meta.id == own }?.removalAllowed ?: true
    }

    /** HV-17: the estimate shown while the combs are typed; null for no or invalid combs and without a [weight]. */
    fun estimate(combs: String, weight: Grams?): Grams? {
        val count = (parseWholeNumber(combs) as? Validated.Valid)?.value ?: return null
        if (weight == null || count !in HarvestRemoval.COMBS) return null
        return Grams(count * weight.value)
    }

    /** HV-17: the weight of a full honey comb of the colony's hive type; null without a hive, a type or a weight. */
    fun combWeight(
        colonyId: UUID,
        placements: List<ColonyPlacement>,
        hives: List<Hive>,
        ownTypes: List<OwnHiveType>,
        settings: List<HiveTypeSetting>,
    ): Grams? {
        val hive = hiveOf(colonyId, placements, hives) ?: return null
        hive.type?.let { type -> return HiveTypes.combWeight(type, settings.firstOrNull { it.code == type }) }
        val own = hive.ownTypeId ?: return null
        return ownTypes.firstOrNull { it.meta.id == own }?.combWeight
    }

    /** The hive the colony lives in now, or null. */
    fun hiveOf(colonyId: UUID, placements: List<ColonyPlacement>, hives: List<Hive>): Hive? {
        val hiveId = Placements.currentHive(colonyId, placements) ?: return null
        return hives.firstOrNull { it.meta.id == hiveId }
    }
}
