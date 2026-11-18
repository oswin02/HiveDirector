package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.calculation.RemovalYield
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import java.util.UUID

/** BT-08: the yield section of the colony detail, put there by `:app`: the last years with a removal and the quotient to the average. */
@Composable
fun ColonyYield(
    colonyId: UUID,
    viewModel: ColonyYieldViewModel = hiltViewModel<ColonyYieldViewModel, ColonyYieldViewModel.Factory>(
        key = "colony-yield/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) return
    Column {
        SectionTitle(stringResource(R.string.queens_yield))
        if (state.years.isEmpty()) Text(stringResource(R.string.queens_yield_empty), style = MaterialTheme.typography.bodyMedium)
        state.years.forEach { FactItem(it.year.toString(), yieldText(it)) }
    }
}

/** "62.0 kg · Quotient 1.12", "about" before the amount when an estimate from combs is in it. */
@Composable
internal fun yieldText(yield: RemovalYield): String {
    val kg = yield.grams / 1000.0
    val amount = stringResource(if (yield.estimated) R.string.queens_yield_amount_estimated else R.string.queens_yield_amount, kg)
    return listOfNotNull(amount, yield.quotient?.let { stringResource(R.string.queens_yield_quotient, it) }).joinToString(" · ")
}
