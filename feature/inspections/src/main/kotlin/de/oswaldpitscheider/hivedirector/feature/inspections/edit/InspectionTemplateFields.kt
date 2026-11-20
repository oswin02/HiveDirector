package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionTemplateInput
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.label

/**
 * TP-04: the values of an inspection held by a template, each of them optional. Filled into the template edit of
 * `:feature:templates` by `:app`. Tapping the picked number of a scale clears it.
 */
@Composable
fun InspectionTemplateFields(values: InspectionTemplateInput, onChange: (InspectionTemplateInput) -> Unit) {
    fun Int?.toggle(number: Int) = if (this == number) null else number
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScaleField(stringResource(R.string.inspections_strength), values.strength, null) {
            onChange(values.copy(strength = values.strength.toggle(it)))
        }
        FormTextField(
            label = stringResource(R.string.inspections_brood_frames),
            value = values.broodFrames?.toString().orEmpty(),
            onValueChange = { text -> onChange(values.copy(broodFrames = text.filter(Char::isDigit).take(2).toIntOrNull())) },
            wholeNumber = true,
        )
        YesNoField(stringResource(R.string.inspections_eggs_seen), values.eggsSeen) { onChange(values.copy(eggsSeen = it)) }
        YesNoField(stringResource(R.string.inspections_open_brood_seen), values.openBroodSeen) { onChange(values.copy(openBroodSeen = it)) }
        YesNoField(stringResource(R.string.inspections_capped_brood_seen), values.cappedBroodSeen) {
            onChange(values.copy(cappedBroodSeen = it))
        }
        YesNoField(stringResource(R.string.inspections_queen_seen), values.queenSeen) { onChange(values.copy(queenSeen = it)) }
        DropdownField(
            label = stringResource(R.string.inspections_queen_cells),
            options = InspectionEditViewModel.QUEEN_CELL_OPTIONS.map { it to stringResource(it.label()) },
            selected = values.queenCells,
            onSelect = { onChange(values.copy(queenCells = it)) },
        )
        YesNoField(stringResource(R.string.inspections_queenless_suspected), values.queenlessSuspected) {
            onChange(values.copy(queenlessSuspected = it))
        }
        ScaleField(stringResource(R.string.inspections_food_stores), values.foodStores, null) {
            onChange(values.copy(foodStores = values.foodStores.toggle(it)))
        }
        // BT-03: the breeding traits are fields of the templates like the others.
        TraitField(Trait.GENTLENESS, values.gentleness) { onChange(values.copy(gentleness = it)) }
        TraitField(Trait.CALMNESS, values.calmness) { onChange(values.copy(calmness = it)) }
        TraitField(Trait.SWARM_TENDENCY, values.swarmTendency) { onChange(values.copy(swarmTendency = it)) }
        // TP-04: the combs given and taken of IN-14.
        var combsOpen by rememberSaveable { mutableStateOf(!values.combChanges.isEmpty) }
        CombFields(values.combChanges, combsOpen, { combsOpen = !combsOpen }) { onChange(values.copy(combChanges = it)) }
    }
}
