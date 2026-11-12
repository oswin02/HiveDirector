package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.ui.R
import java.util.UUID

/**
 * TR-03, TR-09: "Medicine from", the purchase of the medicine. "No purchase" comes first, then the [purchases] as
 * "date · product · batch" in the order given (newest first); with many purchases the list is searchable (LO-12).
 */
@Composable
fun PurchasePicker(purchases: List<MedicinePurchase>, selected: UUID?, onSelect: (UUID?) -> Unit) {
    val dates = rememberDateFormatter()
    val none = stringResource(R.string.core_ui_purchase_none)
    val options = listOf<Pair<UUID?, String>>(null to none) +
        purchases.map { it.meta.id to listOfNotNull(dates.format(it.purchasedOn), it.product, it.batchNumber).joinToString(" · ") }
    PickerField(label = stringResource(R.string.core_ui_purchase), options = options, selected = selected, onSelect = onSelect)
}
