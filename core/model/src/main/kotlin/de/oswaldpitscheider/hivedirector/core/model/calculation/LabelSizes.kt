package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType

/** HT-13, HV-29, ADR 0062: the label size of a hive or a container from its type; null uses the settings. */
object LabelSizes {
    fun of(hive: Hive, ownTypes: List<OwnHiveType>, settings: List<HiveTypeSetting>): LabelSize? {
        hive.type?.let { type -> return settings.firstOrNull { it.code == type }?.labelSize }
        val own = hive.ownTypeId ?: return null
        return ownTypes.firstOrNull { it.meta.id == own }?.labelSize
    }

    fun of(container: HarvestContainer, types: List<ContainerType>): LabelSize? =
        container.typeId?.let { id -> types.firstOrNull { it.meta.id == id }?.labelSize }

    /** QR-11, QR-52: the page of the settings with the label size of a type; margin and gap stay. */
    fun page(base: LabelPage, size: LabelSize?): LabelPage =
        size?.let { base.copy(labelWidthMm = it.widthMm, labelHeightMm = it.heightMm) } ?: base
}
