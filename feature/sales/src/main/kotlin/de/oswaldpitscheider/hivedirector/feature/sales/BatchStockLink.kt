package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.foundation.clickable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import java.util.UUID

/**
 * SA-11: the row a batch of the honey harvest shows to open its stock and sales. `:app` puts it into the harvest screen,
 * only while the business area is open (BU-02, BU-03).
 */
@Composable
fun BatchStockLink(batchId: UUID, onOpen: (UUID) -> Unit) {
    HorizontalDivider()
    ListItem(
        headlineContent = { Text(stringResource(R.string.batch_stock_link)) },
        supportingContent = { Text(stringResource(R.string.batch_stock_link_hint)) },
        modifier = Modifier.clickable { onOpen(batchId) },
    )
}
