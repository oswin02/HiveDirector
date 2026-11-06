package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.ui.R

/** HT-02: the name of a predefined type in the app's language. */
@StringRes
fun HiveType.nameRes(): Int = when (this) {
    HiveType.DADANT -> R.string.core_ui_hive_type_dadant
    HiveType.ZANDER -> R.string.core_ui_hive_type_zander
    HiveType.DEUTSCH_NORMALMASS -> R.string.core_ui_hive_type_deutsch_normalmass
    HiveType.LANGSTROTH -> R.string.core_ui_hive_type_langstroth
    HiveType.NUCLEUS_BOX -> R.string.core_ui_hive_type_nucleus_box
    HiveType.MATING_NUC -> R.string.core_ui_hive_type_mating_nuc
}

/** HT-07: what a hive shows as its type, "deleted type" for an own type deleted elsewhere (HT-06). */
@Composable
fun hiveTypeText(label: HiveTypeLabel): String = when (label) {
    is HiveTypeLabel.Predefined -> label.name ?: stringResource(label.type.nameRes())
    is HiveTypeLabel.Own -> label.name
    HiveTypeLabel.DeletedOwn -> stringResource(R.string.core_ui_hive_type_deleted)
}

/** HT-03, HT-08: a type to pick, or "No type". */
@Composable
fun hiveTypeText(choice: HiveTypeChoice): String = when (choice) {
    is HiveTypeChoice.Predefined -> choice.name ?: stringResource(choice.type.nameRes())
    is HiveTypeChoice.Own -> choice.name
    HiveTypeChoice.None -> stringResource(R.string.core_ui_hive_type_none)
}

/** HT-10: the name of a label colour, for screen readers. */
@StringRes
fun LabelColour.nameRes(): Int = when (this) {
    LabelColour.BLUE -> R.string.core_ui_colour_blue
    LabelColour.GREEN -> R.string.core_ui_colour_green
    LabelColour.RED -> R.string.core_ui_colour_red
    LabelColour.PURPLE -> R.string.core_ui_colour_purple
    LabelColour.ORANGE -> R.string.core_ui_colour_orange
    LabelColour.PINK -> R.string.core_ui_colour_pink
    LabelColour.TEAL -> R.string.core_ui_colour_teal
    LabelColour.BROWN -> R.string.core_ui_colour_brown
    LabelColour.OLIVE -> R.string.core_ui_colour_olive
    LabelColour.GREY -> R.string.core_ui_colour_grey
}
