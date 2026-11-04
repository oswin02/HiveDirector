package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.feature.hives.R

/** HM-21, HM-30, HM-40: picks a hive for a colony from the list, or by scanning its label with the button next to it. */
@Composable
internal fun <T> HivePicker(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onScan: () -> Unit,
    error: String? = null,
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.weight(1f)) { PickerField(label, options, selected, onSelect, error) }
        IconButton(onClick = onScan, modifier = Modifier.padding(start = 4.dp, top = 8.dp)) {
            Icon(painterResource(UiR.drawable.ic_qr_code_scanner), stringResource(R.string.hives_scan_hive))
        }
    }
}
