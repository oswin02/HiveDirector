package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import java.util.UUID

/** A type to pick or filter by (HT-03, HT-08). */
sealed interface HiveTypeChoice {
    /** [name] is the name changed in the settings (HT-11); null shows the name in the app's language. */
    data class Predefined(val type: HiveType, val name: String? = null) : HiveTypeChoice

    data class Own(val id: UUID, val name: String) : HiveTypeChoice

    data object None : HiveTypeChoice
}

/** What a hive shows as its type (HT-07). */
sealed interface HiveTypeLabel {
    data class Predefined(val type: HiveType, val name: String? = null) : HiveTypeLabel

    data class Own(val name: String) : HiveTypeLabel

    data object DeletedOwn : HiveTypeLabel
}

/** Hive types as they are offered and shown (HT-03, HT-05 to HT-08, ADR 0042). */
object HiveTypes {
    /** HT-03: the predefined types in their order, the [own] types in natural order, then "No type". */
    fun choices(own: List<OwnHiveType>, settings: List<HiveTypeSetting> = emptyList()): List<HiveTypeChoice> =
        HiveType.entries.map { type -> HiveTypeChoice.Predefined(type, name(type, settings.firstOrNull { it.code == type })) } +
            own.sortedWith(compareBy(NaturalOrder) { it.name }).map { HiveTypeChoice.Own(it.meta.id, it.name) } +
            HiveTypeChoice.None

    /**
     * HT-05 to HT-07: the predefined type, which wins over an own type that only a damaged file adds; the current name
     * of the own type from [ownNames]; "deleted type" for an own type deleted elsewhere; null for no type.
     */
    fun label(hive: Hive, ownNames: Map<UUID, String>, settings: List<HiveTypeSetting> = emptyList()): HiveTypeLabel? {
        hive.type?.let { type -> return HiveTypeLabel.Predefined(type, name(type, settings.firstOrNull { it.code == type })) }
        val own = hive.ownTypeId ?: return null
        return ownNames[own]?.let { HiveTypeLabel.Own(it) } ?: HiveTypeLabel.DeletedOwn
    }

    /** HT-12, HV-18: honey can be removed, unless the setting or the default of the type says no. */
    fun removalAllowed(type: HiveType, setting: HiveTypeSetting?): Boolean =
        setting?.removalAllowed ?: (type != HiveType.NUCLEUS_BOX && type != HiveType.MATING_NUC)

    /** HV-20: the weight of a full honey comb of the type; null while none is set. */
    fun combWeight(type: HiveType, setting: HiveTypeSetting?): Grams? = setting?.combWeight

    /** HT-11: the changed name of the type; null shows the name in the app's language (HT-12). */
    fun name(type: HiveType, setting: HiveTypeSetting?): String? = setting?.name

    /** HT-08: the hive has the type of [choice]; "No type" only matches hives without any. */
    fun matches(choice: HiveTypeChoice, hive: Hive): Boolean = when (choice) {
        is HiveTypeChoice.Predefined -> hive.type == choice.type
        is HiveTypeChoice.Own -> hive.type == null && hive.ownTypeId == choice.id
        HiveTypeChoice.None -> hive.type == null && hive.ownTypeId == null
    }

    /** The entry of [choices] the hive has; null for an own type that is no longer offered (HT-06). */
    fun choiceOf(hive: Hive, choices: List<HiveTypeChoice>): HiveTypeChoice? = choices.firstOrNull { matches(it, hive) }
}
