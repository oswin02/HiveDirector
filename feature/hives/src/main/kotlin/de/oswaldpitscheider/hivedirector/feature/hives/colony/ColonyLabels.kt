package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.annotation.StringRes
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.feature.hives.R

@StringRes
internal fun ColonyStatus.label(): Int = when (this) {
    ColonyStatus.ACTIVE -> R.string.hives_status_colony_active
    ColonyStatus.DEAD -> R.string.hives_status_dead
    ColonyStatus.MERGED -> R.string.hives_status_merged
    ColonyStatus.SOLD -> R.string.hives_status_sold
    ColonyStatus.ABSCONDED -> R.string.hives_status_absconded
}

@StringRes
internal fun ColonyOrigin.label(): Int = when (this) {
    ColonyOrigin.SWARM -> R.string.hives_origin_swarm
    ColonyOrigin.SPLIT -> R.string.hives_origin_split
    ColonyOrigin.PURCHASED -> R.string.hives_origin_purchased
    ColonyOrigin.PACKAGE -> R.string.hives_origin_package
    ColonyOrigin.OTHER -> R.string.hives_origin_other
}
