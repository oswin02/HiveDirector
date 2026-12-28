package de.oswaldpitscheider.hivedirector.feature.weather

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.ui.component.oneDecimal
import de.oswaldpitscheider.hivedirector.core.ui.layout.LocalSnackbarHostState
import kotlinx.coroutines.launch
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.BloomPlant
import de.oswaldpitscheider.hivedirector.core.model.GrowingDegreeSum
import de.oswaldpitscheider.hivedirector.core.model.weather.FetchProgress
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.CourseChart
import de.oswaldpitscheider.hivedirector.core.ui.component.CourseLine
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.component.MenuEntry
import de.oswaldpitscheider.hivedirector.core.ui.component.MoreMenu
import de.oswaldpitscheider.hivedirector.core.ui.component.WarningText
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.core.ui.state.ProgressNote
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** GD-06: the chosen stations with their sum, or the course of one of them (GD-18). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeatherScreen(onChooseStation: () -> Unit, onBack: () -> Unit, viewModel: WeatherViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // GD-11, GD-13: opening the screen fetches, leaving it stops the fetching.
    LifecycleResumeEffect(viewModel) {
        viewModel.open()
        onPauseOrDispose { viewModel.stop() }
    }
    val course = state.course
    BackHandler(enabled = course != null) { viewModel.select(null) }
    ReadableScaffold(
        topBar = {
            AppTopBar(
                title = course?.name ?: stringResource(R.string.weather_title),
                onBack = if (course != null) ({ viewModel.select(null) }) else onBack,
                actions = {
                    if (course == null && state.cards.size < ChosenStation.MAX) {
                        AddAction(stringResource(R.string.weather_choose_station), onChooseStation)
                    }
                },
            )
        },
    ) { padding ->
        val snackbar = LocalSnackbarHostState.current
        val scope = rememberCoroutineScope()
        val removedText = stringResource(R.string.weather_station_removed)
        val undoText = stringResource(R.string.weather_undo)
        // GD-08: a removed station can be put back from the message.
        fun removeWithUndo(code: String) {
            viewModel.remove(code)
            scope.launch {
                val result = snackbar?.showSnackbar(removedText, actionLabel = undoText, duration = SnackbarDuration.Long)
                if (result == SnackbarResult.ActionPerformed) viewModel.undoRemove()
            }
        }
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                !state.loaded -> LoadingIndicator()
                course != null -> CourseContent(course, viewModel)
                state.cards.isEmpty() -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyMessage(stringResource(R.string.weather_empty))
                    Button(onClick = onChooseStation) { Text(stringResource(R.string.weather_choose_station)) }
                }
                else -> PullToRefreshBox(
                    isRefreshing = state.cards.any { it.loading != null },
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.cards, key = { it.code }) { card ->
                            SwipeToRemove(onRemove = { removeWithUndo(card.code) }) {
                                StationCardView(
                                    card,
                                    onOpen = { viewModel.select(card.code) },
                                    onRemove = { removeWithUndo(card.code) },
                                    onRetry = { viewModel.retry(card.code) },
                                    onCompare = { viewModel.compareWithLastYear(card.code) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** GD-08: a station is removed by swiping the card to the left. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToRemove(onRemove: () -> Unit, content: @Composable () -> Unit) {
    // Not saved: a card that comes back with "Undo" must not start out swiped away again.
    val threshold = SwipeToDismissBoxDefaults.positionalThreshold
    val state = remember { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, threshold) }
    // A stable callback: SwipeToDismissBox calls it again whenever it changes, which would remove the station again.
    val current by rememberUpdatedState(onRemove)
    val dismissed = remember { { _: SwipeToDismissBoxValue -> current() } }
    // Only the swipe to the left is enabled, so any dismissed direction removes the station.
    SwipeToDismissBox(state = state, backgroundContent = {}, enableDismissFromStartToEnd = false, onDismiss = dismissed) { content() }
}

@Composable
private fun StationCardView(
    card: StationCard,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onRetry: () -> Unit,
    onCompare: () -> Unit,
) {
    val dates = rememberDateFormatter()
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                MoreMenu(listOf(MenuEntry(stringResource(R.string.weather_remove_station), onClick = onRemove)))
            }
            val sum = card.sum
            if (sum == null) {
                if (card.loading == null && card.pause == null) Text(stringResource(R.string.weather_no_data), style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(oneDecimal(sum), style = MaterialTheme.typography.headlineSmall)
                val bloom = when {
                    card.currentBloom?.reachedOn != null ->
                        stringResource(R.string.weather_bloom_since, bloomNames(card.currentBloom.plants), dates.format(card.currentBloom.reachedOn))
                    card.nextBloom?.estimate != null ->
                        stringResource(R.string.weather_bloom_next_estimate, bloomNames(card.nextBloom.plants), dates.format(card.nextBloom.estimate.date))
                    card.nextBloom?.toGo != null ->
                        stringResource(R.string.weather_bloom_next, bloomNames(card.nextBloom.plants), oneDecimal(card.nextBloom.toGo))
                    else -> null
                }
                if (bloom != null) Text(bloom, style = MaterialTheme.typography.bodyLarge)
                card.asOf?.let { Text(stringResource(R.string.weather_as_of, dates.format(it)), style = MaterialTheme.typography.bodyMedium) }
                if (card.daysWithoutData > 0) {
                    Text(
                        pluralStringResource(R.plurals.weather_days_without_data, card.daysWithoutData, card.daysWithoutData),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            card.loading?.let { ProgressNote(progressText(R.string.weather_loading_of, R.string.weather_loading, it.progress)) }
            card.pause?.let { pause ->
                // GD-12: not an error of the beekeeper, so the warning colour and not the error colour.
                WarningText(
                    stringResource(if (pause.reason == PauseReason.NO_CONNECTION) R.string.weather_no_connection else R.string.weather_paused),
                )
                TextButton(onClick = onRetry) { Text(stringResource(R.string.weather_try_again)) }
            }
            when (val compare = card.compare) {
                Compare.Available -> if (card.loading == null) {
                    OutlinedButton(onClick = onCompare, enabled = card.pause == null) { Text(stringResource(R.string.weather_compare)) }
                }
                is Compare.Loading -> ProgressNote(progressText(R.string.weather_compare_loading_of, R.string.weather_compare_loading, compare.progress))
                Compare.Loaded -> Unit
            }
        }
    }
}

@Composable
private fun progressText(withNumbers: Int, without: Int, progress: FetchProgress?): String =
    if (progress == null) stringResource(without) else stringResource(withNumbers, progress.stepsDone, progress.stepsTotal)

/** GD-18: the lines of the years, the threshold line and the values of the picked day. */
@Composable
private fun CourseContent(course: Course, viewModel: WeatherViewModel) {
    val dates = rememberDateFormatter()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CourseChart(
            lines = course.series.map { CourseLine(it.values, thin = !it.current) },
            threshold = GrowingDegreeSum.THRESHOLD,
            selectedSlot = course.selectedSlot,
            onSelect = viewModel::selectSlot,
            description = stringResource(R.string.weather_course_description, course.year, course.name),
        )
        Text(
            stringResource(R.string.weather_course_legend, oneDecimal(GrowingDegreeSum.THRESHOLD)) +
                if (course.series.size > 1) " " + stringResource(R.string.weather_course_earlier_legend, course.series.drop(1).joinToString { it.year.toString() }) else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val detail = course.detail
        if (detail == null) {
            Text(stringResource(R.string.weather_course_hint), style = MaterialTheme.typography.bodyMedium)
        } else {
            DayDetailView(detail, dates)
        }
        BloomGuideView(course.bloom, dates)
    }
}

/** GD-23: the guide values for blooms with the day reached this year or how much is to go. */
@Composable
private fun BloomGuideView(bloom: List<BloomStatus>, dates: DateTimeFormatter) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.weather_bloom_title), style = MaterialTheme.typography.titleMedium)
        bloom.forEach { status ->
            // GD-29: words mark a derived value.
            val row = if (status.approximate) R.string.weather_bloom_row_approximate else R.string.weather_bloom_row
            val toGo = oneDecimal(status.toGo ?: 0.0)
            val estimate = status.estimate
            val statusText = status.reachedOn?.let { stringResource(R.string.weather_reached, dates.format(it)) }
                ?: when {
                    estimate == null -> stringResource(R.string.weather_bloom_to_go, toGo)
                    estimate.hasRange -> stringResource(
                        R.string.weather_bloom_to_go_range, toGo, dates.format(estimate.date),
                        dates.format(estimate.earliest), dates.format(estimate.latest),
                    )
                    else -> stringResource(R.string.weather_bloom_to_go_estimate, toGo, dates.format(estimate.date))
                }
            Text(
                stringResource(row, stringResource(bloomName(status.plant)), status.value.toInt().toString(), statusText),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Text(
            stringResource(R.string.weather_bloom_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (bloom.any { it.approximate }) {
            Text(
                stringResource(R.string.weather_bloom_note_approximate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** GD-17: the names of the plants that share a guide value, e.g. "Forsythia and Winter heath". */
@Composable
private fun bloomNames(plants: List<BloomPlant>): String =
    plants.map { stringResource(bloomName(it)) }.reduce { all, next -> stringResource(R.string.weather_bloom_and, all, next) }

private fun bloomName(plant: BloomPlant): Int = when (plant) {
    BloomPlant.LIVERLEAF -> R.string.weather_bloom_liverleaf
    BloomPlant.HAZEL -> R.string.weather_bloom_hazel
    BloomPlant.COLTSFOOT -> R.string.weather_bloom_coltsfoot
    BloomPlant.GOAT_WILLOW -> R.string.weather_bloom_goat_willow
    BloomPlant.FORSYTHIA -> R.string.weather_bloom_forsythia
    BloomPlant.WINTER_HEATH -> R.string.weather_bloom_winter_heath
    BloomPlant.ALPENROSE -> R.string.weather_bloom_alpenrose
    BloomPlant.BIRCH -> R.string.weather_bloom_birch
    BloomPlant.CHERRY -> R.string.weather_bloom_cherry
    BloomPlant.APPLE_DANDELION -> R.string.weather_bloom_apple_dandelion
}

@Composable
private fun DayDetailView(detail: DayDetail, dates: DateTimeFormatter) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(dates.format(detail.date), style = MaterialTheme.typography.titleMedium)
        Text(
            detail.dailyMean?.let { stringResource(R.string.weather_course_mean, oneDecimal(it)) } ?: stringResource(R.string.weather_course_no_mean),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(stringResource(R.string.weather_course_sum, oneDecimal(detail.sum)), style = MaterialTheme.typography.bodyLarge)
        detail.earlier.forEach { (year, sum) ->
            Text(stringResource(R.string.weather_course_earlier_sum, year, oneDecimal(sum)), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
