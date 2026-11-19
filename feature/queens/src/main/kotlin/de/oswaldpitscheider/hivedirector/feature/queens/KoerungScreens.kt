package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungTrait
import de.oswaldpitscheider.hivedirector.core.model.calculation.KoerungCheck
import de.oswaldpitscheider.hivedirector.core.model.calculation.KoerungShare
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** KO-01 to KO-04: records, changes or deletes a Körung result; the shares and the limits show while the counts are typed. */
@Composable
internal fun KoerungEditScreen(
    id: UUID?,
    queenId: UUID?,
    onClose: () -> Unit,
    viewModel: KoerungEditViewModel = hiltViewModel<KoerungEditViewModel, KoerungEditViewModel.Factory>(
        key = "koerung/$id/$queenId",
        creationCallback = { it.create(id, queenId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(if (state.isNew) R.string.queens_koerung_new else R.string.queens_koerung_edit), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        @Composable fun error(field: KoerungField) = state.errors[field]?.let { stringResource(it.message()) }
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                label = stringResource(R.string.queens_test_date),
                date = form.date,
                error = error(KoerungField.DATE),
                onPick = { viewModel.update(form.copy(date = it)) },
                latest = state.today,
            )
            DropdownField(
                label = stringResource(R.string.queens_koerung_kind),
                options = KoerungKind.entries.map { it to stringResource(it.label()) },
                selected = form.kind,
                onSelect = { viewModel.update(form.copy(kind = it)) },
            )
            FormTextField(stringResource(R.string.queens_koerung_wings), form.wingsQueen, { viewModel.update(form.copy(wingsQueen = it)) }, error = error(KoerungField.SAMPLE), wholeNumber = true)
            FormTextField(stringResource(R.string.queens_koerung_workers), form.workers, { viewModel.update(form.copy(workers = it)) }, error = error(KoerungField.SAMPLE), wholeNumber = true)
            FormTextField(stringResource(R.string.queens_koerung_drones), form.drones, { viewModel.update(form.copy(drones = it)) }, error = error(KoerungField.SAMPLE), wholeNumber = true)
            FormTextField(stringResource(R.string.queens_koerung_cubital), form.cubital, { viewModel.update(form.copy(cubital = it)) }, error = error(KoerungField.MEANS), hint = stringResource(R.string.queens_koerung_means_hint))
            FormTextField(stringResource(R.string.queens_koerung_hantel), form.hantel, { viewModel.update(form.copy(hantel = it)) }, error = error(KoerungField.MEANS))
            FormTextField(stringResource(R.string.queens_koerung_discoidal), form.discoidal, { viewModel.update(form.copy(discoidal = it)) }, error = error(KoerungField.MEANS))
            SectionTitle(stringResource(R.string.queens_koerung_counts))
            error(KoerungField.COUNTS)?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            KoerungTrait.entries.forEach { trait ->
                Text(stringResource(trait.label()), style = MaterialTheme.typography.titleSmall)
                KoerungCount.of(trait).forEach { count ->
                    val share = state.shares[trait]?.firstOrNull { it.count == count }
                    FormTextField(
                        label = stringResource(count.label()),
                        value = form.counts[count].orEmpty(),
                        onValueChange = { viewModel.update(form.copy(counts = form.counts + (count to it))) },
                        wholeNumber = true,
                    )
                    share?.let { Text(stringResource(R.string.queens_koerung_share, stringResource(count.label()), percentText(it.percent)), style = MaterialTheme.typography.bodySmall) }
                }
            }
            KoerungChecks(state.shares, state.checks, state.withinLimits)
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.queens_delete_koerung), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

/** KO-03: each limited class with its share, its limit and the source of the limit, and the verdict "within the limits". */
@Composable
internal fun KoerungChecks(shares: Map<KoerungTrait, List<KoerungShare>>, checks: List<KoerungCheck>, withinLimits: Boolean?) {
    if (shares.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        withinLimits?.let {
            Text(
                stringResource(if (it) R.string.queens_koerung_within else R.string.queens_koerung_outside),
                style = MaterialTheme.typography.titleMedium,
                color = if (it) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
            )
        }
        checks.forEach { check ->
            Text(
                stringResource(
                    if (check.within) R.string.queens_koerung_check_within else R.string.queens_koerung_check_outside,
                    stringResource(check.count.label()), percentText(check.percent), check.maxPercent, stringResource(check.source.label()),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
