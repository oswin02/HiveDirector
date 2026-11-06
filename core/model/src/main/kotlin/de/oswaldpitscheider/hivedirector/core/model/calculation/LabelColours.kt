package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType

/** The frame colour of a label (QR-37, ADR 0047), as 0xRRGGBB. */
object LabelColours {
    /** A hive without a type, an own type deleted elsewhere, and labels printed in advance. */
    const val HONEY = 0xF2B33D

    /** QR-43: the frame colour of the labels of containers, none of the colours of the hive types. */
    const val CONTAINER = 0x78909C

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

    /** HT-11: the colour changed in the setting of the type, else the fixed one. */
    fun of(type: HiveType, setting: HiveTypeSetting?): Int = (setting?.colour ?: colourOf(type)).rgb

    /** QR-37: the predefined type wins over an own type, which only a damaged file adds as well (HT-01). */
    fun of(hive: Hive, ownTypes: List<OwnHiveType>, settings: List<HiveTypeSetting> = emptyList()): Int {
        hive.type?.let { type -> return of(type, settings.firstOrNull { it.code == type }) }
        val own = hive.ownTypeId ?: return HONEY
        return ownTypes.firstOrNull { it.meta.id == own }?.colour?.rgb ?: HONEY
    }

    /** HT-10: the first palette colour no predefined and no other live own type has, else the first one. */
    fun suggest(ownTypes: List<OwnHiveType>): LabelColour {
        val taken = HiveType.entries.map(::colourOf).toSet() + ownTypes.map { it.colour }
        return LabelColour.entries.firstOrNull { it !in taken } ?: LabelColour.entries.first()
    }

    /** QR-28: the darker band behind the app line. */
    fun band(rgb: Int): Int {
        fun dark(shift: Int) = ((rgb shr shift and 0xFF) * 3 / 4) shl shift
        return dark(16) or dark(8) or dark(0)
    }

    /** QR-31: black or white, whichever contrasts more with [rgb]; for any colour at least 4.5 : 1. */
    fun textOn(rgb: Int): Int = if (contrast(WHITE, rgb) >= contrast(BLACK, rgb)) WHITE else BLACK

    /** The contrast ratio of two colours after WCAG 2, from 1 to 21. */
    fun contrast(a: Int, b: Int): Double {
        val (light, dark) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }

    private const val WHITE = 0xFFFFFF
    private const val BLACK = 0x000000

    private fun luminance(rgb: Int): Double {
        fun channel(shift: Int): Double {
            val c = (rgb shr shift and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
