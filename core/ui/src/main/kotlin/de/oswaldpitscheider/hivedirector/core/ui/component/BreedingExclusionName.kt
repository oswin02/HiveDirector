package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.annotation.StringRes
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.ui.R

/** BT-12: the name of the reason a colony is excluded from breeding. */
@StringRes
fun BreedingExclusion.nameRes(): Int = when (this) {
    BreedingExclusion.CHALKBROOD -> R.string.core_ui_exclusion_chalkbrood
    BreedingExclusion.STONEBROOD -> R.string.core_ui_exclusion_stonebrood
    BreedingExclusion.OTHER -> R.string.core_ui_exclusion_other
}
