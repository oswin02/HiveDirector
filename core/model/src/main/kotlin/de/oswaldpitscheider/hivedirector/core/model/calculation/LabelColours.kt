package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType

/** The frame colour of a label (QR-37, ADR 0047), as 0xRRGGBB. */
object LabelColours {
    /** A hive without a type, an own type deleted elsewhere, and labels printed in advance. */
    const val HONEY = 0xF2B33D

    /** The fixed colours of the predefined types, in the palette (ADR 0047). */
    private fun colourOf(type: HiveType): LabelColour = when (type) {
        HiveType.DADANT -> LabelColour.BLUE
        HiveType.ZANDER -> LabelColour.GREEN
        HiveType.DEUTSCH_NORMALMASS -> LabelColour.RED
        HiveType.LANGSTROTH -> LabelColour.PURPLE
        HiveType.NUCLEUS_BOX -> LabelColour.ORANGE
        HiveType.MATING_NUC -> LabelColour.PINK
    }

    fun of(type: HiveType): Int = colourOf(type).rgb

    /** QR-37: the predefined type wins over an own type, which only a damaged file adds as well (HT-01). */
    fun of(hive: Hive, ownTypes: List<OwnHiveType>): Int {
        hive.type?.let { return of(it) }
        val own = hive.ownTypeId ?: return HONEY
        return ownTypes.firstOrNull { it.meta.id == own }?.colour?.rgb ?: HONEY
    }

    /** HT-10: the first palette colour no predefined and no other live own type has, else the first one. */
    fun suggest(ownTypes: List<OwnHiveType>): LabelColour {
        val taken = HiveType.entries.map(::colourOf).toSet() + ownTypes.map { it.colour }
        return LabelColour.entries.firstOrNull { it !in taken } ?: LabelColour.entries.first()
    }
}
