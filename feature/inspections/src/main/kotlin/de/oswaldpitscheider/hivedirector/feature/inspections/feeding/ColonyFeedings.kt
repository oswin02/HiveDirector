package de.oswaldpitscheider.hivedirector.feature.inspections.feeding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.amountLabel
import de.oswaldpitscheider.hivedirector.feature.inspections.label
import java.util.Locale
import java.util.UUID

/** "5 l" or "2,5 kg": the amount with its unit in the language of the device. */
@Composable
internal fun feedAmountText(milli: Int, unit: FeedUnit): String =
    stringResource(unit.amountLabel(), FeedAmounts.number(milli, currentLocale()))

@Composable
internal fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

/** FD-09: "5 l sugar syrup 3:2" or "2,5 kg fondant · Apifonda"; without an amount the feed and the product only. */
@Composable
internal fun feedingSummary(feeding: Feeding): String = listOfNotNull(
    listOfNotNull(feeding.amountMilli?.let { feedAmountText(it, feeding.unit) }, stringResource(feeding.feed.label())).joinToString(" "),
    feeding.product,
).joinToString(" · ")

/** FD-10: "Fed in 2026: 18 l · 2,5 kg" below the actions of the colony detail; a tap opens the list (FD-11). Not shown without an amount this year. */
@Composable
fun ColonyFeedings(
    colonyId: UUID,
    onOpen: () -> Unit,
    viewModel: ColonyFeedingsViewModel = hiltViewModel<ColonyFeedingsViewModel, ColonyFeedingsViewModel.Factory>(
        key = "feedings/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val feedings by viewModel.state.collectAsStateWithLifecycle()
    if (feedings.totals.isEmpty()) return
    val amounts = feedings.totals.map { (unit, milli) -> feedAmountText(milli, unit) }.joinToString(" · ")
    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onOpen)) {
        Text(stringResource(R.string.inspections_fed_in, feedings.year, amounts), style = MaterialTheme.typography.bodyLarge)
    }
}

/** FD-09: a feeding in the colony history and "Recent"; a tap opens it (FD-07). */
@Composable
fun FeedingHistoryRow(feeding: Feeding, onOpen: (UUID) -> Unit) {
    ListItem(
        overlineContent = { Text(stringResource(R.string.inspections_feeding_kind)) },
        headlineContent = { Text(rememberDateFormatter().format(feeding.date)) },
        supportingContent = { Text(feedingSummary(feeding)) },
        modifier = Modifier.clickable { onOpen(feeding.meta.id) },
    )
}
