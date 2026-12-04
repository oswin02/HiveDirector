package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** RS-15: on the page of a hive, the running series it is a mating nuc of; a tap opens the series. */
@Composable
fun HiveRearingSeries(
    hiveId: UUID,
    onOpen: (UUID) -> Unit,
    viewModel: HiveRearingSeriesViewModel = hiltViewModel<HiveRearingSeriesViewModel, HiveRearingSeriesViewModel.Factory>(
        key = "rearing-hive/$hiveId",
        creationCallback = { it.create(hiveId) },
    ),
) {
    val series by viewModel.series.collectAsStateWithLifecycle()
    series.forEach { one ->
        FactItem(
            stringResource(R.string.rearing_nuc_of),
            one.name,
            modifier = Modifier.fillMaxWidth(),
            onClick = { onOpen(one.id) },
            icon = UiR.drawable.ic_hive,
        )
    }
}
