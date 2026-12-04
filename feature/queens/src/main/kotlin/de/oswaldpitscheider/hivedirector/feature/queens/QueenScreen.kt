package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.ui.component.nameRes
import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.QueenBadge
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.format.scoreText
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** QN-01 to QN-13: a queen with her facts, her pedigree and her colonies; editing is the pencil in the top bar (LF-13). */
@Composable
internal fun QueenScreen(
    id: UUID,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onAssign: () -> Unit,
    onOpenQueen: (UUID) -> Unit,
    onOpenColony: (UUID) -> Unit,
    onAddKoerung: () -> Unit,
    onOpenKoerung: (UUID) -> Unit,
    rearingSeries: @Composable (UUID) -> Unit,
    viewModel: QueenViewModel = hiltViewModel<QueenViewModel, QueenViewModel.Factory>(key = "queen/$id", creationCallback = { it.create(id) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val page = state.page
    val title = page?.let { queenName(it.queen.year, it.queen.studbookNumber) }.orEmpty()
    ReadableScaffold(
        topBar = {
            AppTopBar(title, onBack = onClose) {
                IconButton(onClick = onEdit) { Icon(painterResource(UiR.drawable.ic_edit), contentDescription = stringResource(UiR.string.core_ui_edit)) }
            }
        },
    ) { padding ->
        if (state.loading || page == null) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val queen = page.queen
        val dates = rememberDateFormatter()
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            QueenBadge(queen.year, size = 52.dp)
            queen.year?.let { year ->
                val colour = page.colour?.let { stringResource(it.label()) }
                FactItem(stringResource(R.string.queens_year), listOfNotNull(year.toString(), colour).joinToString(" · "))
            }
            queen.studbookNumber?.let { FactItem(stringResource(R.string.queens_number), it) }
            FactItem(
                stringResource(R.string.queens_status),
                listOfNotNull(stringResource(queen.status.label()), queen.statusDate?.let(dates::format)).joinToString(" · "),
            )
            queen.breed?.let { FactItem(stringResource(R.string.queens_breed), stringResource(it.label())) }
            queen.line?.let { FactItem(stringResource(R.string.queens_line), it) }
            queen.origin?.let { FactItem(stringResource(R.string.queens_origin), stringResource(it.label())) }
            queen.marked?.let { FactItem(stringResource(R.string.queens_marked), stringResource(if (it) UiR.string.core_ui_yes else UiR.string.core_ui_no)) }
            queen.clipped?.let { FactItem(stringResource(R.string.queens_clipped), stringResource(if (it) UiR.string.core_ui_yes else UiR.string.core_ui_no)) }
            page.mother?.let { mother -> FactItem(stringResource(R.string.queens_mother), queenName(mother), onClick = { onOpenQueen(mother.id) }) }
                ?: queen.motherText?.let { FactItem(stringResource(R.string.queens_mother), it) }
            queen.father?.let { father ->
                val source = page.fatherQueen?.let { queenName(it) } ?: queen.fatherText
                FactItem(stringResource(R.string.queens_father), listOfNotNull(stringResource(father.label()), source).joinToString(" · "))
            }
            queen.mating?.let { mating ->
                val details = listOfNotNull(stringResource(mating.label()), queen.matingPlace, queen.matingDate?.let(dates::format))
                FactItem(stringResource(R.string.queens_mating), details.joinToString(" · "))
            }
            queen.notes?.let { FactItem(stringResource(R.string.queens_notes), it) }
            // RS-19: the series she was made from, shown by the rearing feature.
            page.rearingSeriesId?.let { rearingSeries(it) }
            // BT-12: the colony she heads is excluded from breeding.
            page.exclusion?.let { FactItem(stringResource(R.string.queens_exclusion), stringResource(it.nameRes())) }

            Actions(page, onAssign, viewModel::requestEnd)

            HorizontalDivider(Modifier.padding(top = 16.dp))
            SectionTitle(stringResource(R.string.queens_colonies))
            if (page.colonies.isEmpty()) Text(stringResource(R.string.queens_colonies_empty), style = MaterialTheme.typography.bodyMedium)
            page.colonies.forEach { row ->
                FactItem(
                    row.colonyName ?: stringResource(R.string.queens_colony_deleted),
                    period(row.from, row.to),
                    onClick = if (row.colonyName != null) ({ onOpenColony(row.colonyId) }) else null,
                    icon = UiR.drawable.ic_hive,
                )
            }

            // QN-17, BU-02: the breeding functions, only in the extended view.
            if (page.extended) {
                // BT-11: her tests, from the days she headed the colony.
                HorizontalDivider(Modifier.padding(top = 16.dp))
                SectionTitle(stringResource(R.string.queens_varroa))
                if (page.varroa.isEmpty()) Text(stringResource(R.string.queens_varroa_none), style = MaterialTheme.typography.bodyMedium)
                page.varroa.forEach { row -> VarroaRowItem(row.copy(queen = null), colonyName = page.colonies.firstOrNull { it.colonyId == row.colonyId }?.colonyName, onClick = null) }

                // BT-06, BT-07: the assessments of her colonies in the years she headed them.
                HorizontalDivider(Modifier.padding(top = 16.dp))
                SectionTitle(stringResource(R.string.queens_assessment))
                if (page.assessments.isEmpty()) Text(stringResource(R.string.queens_assessment_none), style = MaterialTheme.typography.bodyMedium)
                page.assessments.forEach { AssessmentRowItem(it.row, colonyName = it.colonyName, onClick = null) }

                // KO-06, KO-03: her Körung results, with the verdict against the limits.
                HorizontalDivider(Modifier.padding(top = 16.dp))
                SectionTitle(stringResource(R.string.queens_koerung))
                if (page.koerung.isEmpty()) Text(stringResource(R.string.queens_koerung_none), style = MaterialTheme.typography.bodyMedium)
                page.koerung.forEach { row -> KoerungRowItem(row, onClick = { onOpenKoerung(row.result.meta.id) }) }
                OutlinedButton(onClick = onAddKoerung, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text(stringResource(R.string.queens_koerung_add)) }

                // KO-06, BT-04, BT-05: the traits of her colonies in the years she headed them.
                HorizontalDivider(Modifier.padding(top = 16.dp))
                SectionTitle(stringResource(R.string.queens_traits))
                if (page.traits.isEmpty()) Text(stringResource(R.string.queens_traits_none), style = MaterialTheme.typography.bodyMedium)
                page.traits.forEach { row -> TraitRowItem(row, onClick = if (row.colonyName != null) ({ onOpenColony(row.colonyId) }) else null) }

                // BT-08: the yield of her colonies in the years she headed them.
                HorizontalDivider(Modifier.padding(top = 16.dp))
                SectionTitle(stringResource(R.string.queens_yield))
                if (page.yields.isEmpty()) Text(stringResource(R.string.queens_yield_none), style = MaterialTheme.typography.bodyMedium)
                page.yields.forEach { row ->
                    FactItem(
                        "${row.yield.year} · ${row.colonyName ?: stringResource(R.string.queens_colony_deleted)}",
                        yieldText(row.yield),
                        onClick = if (row.colonyName != null) ({ onOpenColony(row.colonyId) }) else null,
                        icon = UiR.drawable.ic_hive,
                    )
                }

                HorizontalDivider(Modifier.padding(top = 16.dp))
                SectionTitle(stringResource(R.string.queens_pedigree))
                if (page.pedigree.isEmpty() && page.pedigreeEnd == null) Text(stringResource(R.string.queens_pedigree_empty), style = MaterialTheme.typography.bodyMedium)
                page.pedigree.forEachIndexed { index, ancestor ->
                    FactItem(
                        stringResource(R.string.queens_pedigree_generation, index + 1),
                        listOfNotNull(queenName(ancestor), ancestor.line).joinToString(" · "),
                        onClick = { onOpenQueen(ancestor.id) },
                    )
                }
                page.pedigreeEnd?.let { Text(stringResource(R.string.queens_pedigree_outside, it), style = MaterialTheme.typography.bodyMedium) }

                // QN-09: her daughters.
                HorizontalDivider(Modifier.padding(top = 16.dp))
                SectionTitle(stringResource(R.string.queens_daughters))
                if (page.daughters.isEmpty()) Text(stringResource(R.string.queens_daughters_none), style = MaterialTheme.typography.bodyMedium)
                page.daughters.forEach { daughter ->
                    FactItem(queenName(daughter), daughter.line.orEmpty(), onClick = { onOpenQueen(daughter.id) })
                }
            }
        }
    }
    state.ending?.let { ending ->
        EndDialog(ending, onChange = viewModel::updateEnd, onConfirm = viewModel::confirmEnd, onDismiss = viewModel::dismissEnd)
    }
}

/** QN-12, QN-13: assign or move her, and end the assignment of the colony she heads. */
@Composable
private fun Actions(page: QueenPage, onAssign: () -> Unit, onEnd: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onAssign, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (page.currentColonyId == null) R.string.queens_assign_to_colony else R.string.queens_move))
        }
        if (page.currentColonyId != null) {
            OutlinedButton(onClick = onEnd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.queens_end)) }
        }
    }
}

/** QN-13: the day and what became of her; "Keep her status" declines the change. */
@Composable
private fun EndDialog(ending: QueenEnding, onChange: (QueenEnding) -> Unit, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.queens_end)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DateField(
                    label = stringResource(R.string.queens_end_on),
                    date = ending.on,
                    error = ending.error?.let { stringResource(it.message()) },
                    onPick = { onChange(ending.copy(on = it)) },
                    latest = ending.latest,
                )
                DropdownField(
                    label = stringResource(R.string.queens_end_status),
                    options = listOf<Pair<QueenStatus?, String>>(null to stringResource(R.string.queens_status_keep)) +
                        QueenStatus.entries.filter { it != QueenStatus.ACTIVE }.map { it to stringResource(it.label()) },
                    selected = ending.status,
                    onSelect = { onChange(ending.copy(status = it)) },
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(UiR.string.core_ui_ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}

/** KO-06, KO-03: the date and kind of a result and whether it lies within the limits. */
@Composable
private fun KoerungRowItem(row: QueenKoerungRow, onClick: () -> Unit) {
    val dates = rememberDateFormatter()
    val verdict = when (row.withinLimits) {
        true -> R.string.queens_koerung_within
        false -> R.string.queens_koerung_outside
        null -> R.string.queens_koerung_unchecked
    }
    ListItem(
        headlineContent = { Text(stringResource(R.string.queens_koerung_row, dates.format(row.result.date), stringResource(row.result.kind.label()))) },
        supportingContent = {
            Text(
                listOfNotNull(stringResource(verdict), row.papers.takeIf { it > 0 }?.let { stringResource(R.string.queens_koerung_papers_count, it) }).joinToString(" · "),
            )
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}

/** KO-06: "2025 · Linde" with the averages of gentleness and calmness, the lowest swarm tendency and the recordings. */
@Composable
private fun TraitRowItem(row: QueenTraitRow, onClick: (() -> Unit)?) {
    val traits = row.traits
    ListItem(
        headlineContent = { Text("${traits.year} · ${row.colonyName ?: stringResource(R.string.queens_colony_deleted)}") },
        supportingContent = {
            val lines = listOfNotNull(
                traits.gentleness?.let { stringResource(R.string.queens_traits_gentleness, it) },
                traits.calmness?.let { stringResource(R.string.queens_traits_calmness, it) },
                traits.swarmTendency?.let { stringResource(R.string.queens_traits_swarm, scoreText(it.halves)) },
                stringResource(if (traits.belowGuide) R.string.queens_traits_recordings_below else R.string.queens_traits_recordings, traits.recordings),
            )
            Text(lines.joinToString("\n"))
        },
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
    HorizontalDivider()
}
