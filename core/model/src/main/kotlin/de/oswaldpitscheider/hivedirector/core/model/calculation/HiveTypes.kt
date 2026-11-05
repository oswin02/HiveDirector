package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import java.util.UUID

/** A type to pick or filter by (HT-03, HT-08, HT-09). */
sealed interface HiveTypeChoice {
    data class Predefined(val type: HiveType) : HiveTypeChoice

    data class Own(val id: UUID, val name: String) : HiveTypeChoice

    data object None : HiveTypeChoice
}

/** What a hive shows as its type (HT-07). */
sealed interface HiveTypeLabel {
    data class Predefined(val type: HiveType) : HiveTypeLabel

    data class Own(val name: String) : HiveTypeLabel

    data object DeletedOwn : HiveTypeLabel
}

/** Hive types as they are offered and shown (HT-03, HT-05 to HT-08, ADR 0042). */
object HiveTypes {
    /** HT-03: the predefined types in their order, the [own] types in natural order, then "No type". */
    fun choices(own: List<OwnHiveType>): List<HiveTypeChoice> =
        HiveType.entries.map { HiveTypeChoice.Predefined(it) } +
            own.sortedWith(compareBy(NaturalOrder) { it.name }).map { HiveTypeChoice.Own(it.meta.id, it.name) } +
            HiveTypeChoice.None

    /**
     * HT-05 to HT-07: the predefined type, which wins over an own type that only a damaged file adds; the current name
     * of the own type from [ownNames]; "deleted type" for an own type deleted elsewhere; null for no type.
     */
    fun label(hive: Hive, ownNames: Map<UUID, String>): HiveTypeLabel? {
        hive.type?.let { return HiveTypeLabel.Predefined(it) }
        val own = hive.ownTypeId ?: return null
        return ownNames[own]?.let { HiveTypeLabel.Own(it) } ?: HiveTypeLabel.DeletedOwn
    }

    /** HT-08: the hive has the type of [choice]; "No type" only matches hives without any. */
    fun matches(choice: HiveTypeChoice, hive: Hive): Boolean = when (choice) {
        is HiveTypeChoice.Predefined -> hive.type == choice.type
        is HiveTypeChoice.Own -> hive.type == null && hive.ownTypeId == choice.id
        HiveTypeChoice.None -> hive.type == null && hive.ownTypeId == null
    }

    /** The entry of [choices] the hive has; null for an own type that is no longer offered (HT-06). */
    fun choiceOf(hive: Hive, choices: List<HiveTypeChoice>): HiveTypeChoice? = choices.firstOrNull { matches(it, hive) }
}
