package de.oswaldpitscheider.hivedirector.feature.formation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import java.util.UUID

/**
 * CF-10: the section of the colony detail, put there by `:app`: how the colony was formed, with a tap to its mother colony, and the
 * colonies formed from it. A colony without a formation shows nothing.
 */
@Composable
fun ColonyFormationSection(
    colonyId: UUID,
    onOpenColony: (UUID) -> Unit,
    onOpenFormation: (UUID) -> Unit,
    viewModel: ColonyFormationSectionViewModel = hiltViewModel<ColonyFormationSectionViewModel, ColonyFormationSectionViewModel.Factory>(
        key = "colony-formation/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading || (state.origins.isEmpty() && state.formedFrom.isEmpty())) return
    val dates = rememberDateFormatter()
    val deleted = stringResource(R.string.formation_formed_deleted_colony)
    Column {
        if (state.origins.isNotEmpty()) {
            SectionTitle(stringResource(R.string.formation_section_title))
            state.origins.forEach { line ->
                ListItem(
                    headlineContent = { Text(stringResource(R.string.formation_section_line, stringResource(line.kind.label()), dates.format(line.date))) },
                    supportingContent = {
                        val from = when {
                            line.motherId != null -> stringResource(R.string.formation_section_from, line.motherName ?: deleted)
                            line.source != null -> stringResource(R.string.formation_section_source, line.source)
                            else -> null
                        }
                        from?.let { Text(it) }
                    },
                    modifier = Modifier.clickable { if (line.motherId != null && line.motherName != null) onOpenColony(line.motherId) else onOpenFormation(line.id) },
                )
                HorizontalDivider()
            }
        }
        if (state.formedFrom.isNotEmpty()) {
            SectionTitle(stringResource(R.string.formation_section_formed_title))
            state.formedFrom.forEach { line ->
                ListItem(
                    headlineContent = { Text(line.colonyName ?: deleted) },
                    supportingContent = { Text(stringResource(R.string.formation_section_line, stringResource(line.kind.label()), dates.format(line.date))) },
                    modifier = Modifier.clickable { onOpenColony(line.colonyId) },
                )
                HorizontalDivider()
            }
        }
    }
}

/** The title of a section of a page in `titleMedium` (docs/05-ui/ui-patterns.md, "Long pages"). */
@Composable
internal fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
}
