package de.oswaldpitscheider.hivedirector.feature.evaluations

import de.oswaldpitscheider.hivedirector.core.model.calculation.Csv
import de.oswaldpitscheider.hivedirector.core.ui.component.LineChart
import de.oswaldpitscheider.hivedirector.core.ui.component.BarGroup
import de.oswaldpitscheider.hivedirector.core.ui.component.BarChart
import de.oswaldpitscheider.hivedirector.core.ui.component.DataTable
import de.oswaldpitscheider.hivedirector.core.ui.component.MenuEntry
import de.oswaldpitscheider.hivedirector.core.ui.component.MoreMenu
import androidx.compose.ui.Alignment
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalContext
import de.oswaldpitscheider.hivedirector.core.model.calculation.EvaluationCsv
import de.oswaldpitscheider.hivedirector.core.ui.share.CacheFileSharing
import java.io.IOException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryPickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.format.formatMilli
import de.oswaldpitscheider.hivedirector.core.ui.format.formatPercent
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.format.TextStyle
import java.util.UUID

/** EV-01 to EV-08, EV-11: the key figures of a year as sections with tables. */
@Composable
internal fun EvaluationsScreen(onBack: () -> Unit, onOpenSync: () -> Unit, viewModel: EvaluationsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.evaluations_title), onBack = onBack) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val context = LocalContext.current
        // EV-10, LF-22: every table is shared as CSV from the menu of its section.
        val share: (String, List<List<String>>) -> Unit = { name, rows ->
            try {
                val csv = EvaluationCsv.of(rows)
                context.startActivity(
                    CacheFileSharing.shareIntent(context, "evaluations", "$name.csv", "text/csv") { out -> out.write(Csv.fileBytes(csv)) },
                )
                viewModel.csvShared()
            } catch (e: IOException) {
                viewModel.csvFailed(e)
            }
        }
        CompositionLocalProvider(LocalShareTable provides share) { Content(state, viewModel, onOpenSync, padding) }
    }
}

private val LocalShareTable = compositionLocalOf<(String, List<List<String>>) -> Unit> { { _, _ -> } }

@Composable
private fun Content(state: EvaluationsState, viewModel: EvaluationsViewModel, onOpenSync: () -> Unit, padding: androidx.compose.foundation.layout.PaddingValues) {
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DropdownField(
                label = stringResource(R.string.evaluations_year),
                options = state.years.map { it to it.toString() },
                selected = state.year,
                onSelect = viewModel::setYear,
            )
            if (state.apiaries.isNotEmpty()) {
                // EV-01: a searchable list from 16 apiaries on (LO-12).
                ApiaryPickerField(
                    label = stringResource(R.string.evaluations_apiary),
                    options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.evaluations_all_apiaries)) + state.apiaries,
                    selected = state.apiaryId,
                    onSelect = viewModel::setApiary,
                )
            }
            YieldSection(state, viewModel::showAllColonies)
            WinterSection(state)
            TreatmentsSection(state)
            HoursSection(state)
            if (state.folderMissing) {
                Section(stringResource(R.string.evaluations_business_data)) {
                    Text(stringResource(R.string.evaluations_folder_missing))
                    TextButton(onClick = onOpenSync) { Text(stringResource(R.string.evaluations_open_sync)) }
                }
            } else {
                MoneySection(state)
                CostSection(state)
                SalesSection(state)
            }
        }
}

/** The tables of a section register here, so that the menu of the section can share each of them (LF-22). */
private class SectionTables {
    val entries = mutableStateListOf<Pair<String, () -> Unit>>()
}

private val LocalSectionTables = compositionLocalOf<SectionTables?> { null }

/** A section with its title in titleMedium after a divider, and a "⋮" menu with one "Share as CSV" per table (LF-22). */
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val tables = remember { SectionTables() }
    HorizontalDivider()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        MoreMenu(tables.entries.map { (label, share) -> MenuEntry(stringResource(R.string.evaluations_share_table, label), onClick = share) })
    }
    CompositionLocalProvider(LocalSectionTables provides tables) { content() }
}

/**
 * A table of text rows; the first row is the header. [name] is the name of the CSV file and [label] its entry in the menu
 * of the section; [all] gives the rows of the CSV when the table shows only a part of them (EV-02, EV-10).
 */
@Composable
private fun Table(name: String, label: String, rows: List<List<String>>, all: (() -> List<List<String>>)? = null) {
    val share = LocalShareTable.current
    val tables = LocalSectionTables.current
    val current by rememberUpdatedState({ share(name, all?.invoke() ?: rows) })
    val currentLabel by rememberUpdatedState(label)
    DisposableEffect(tables, name) {
        val entry = currentLabel to { current() }
        tables?.entries?.add(entry)
        onDispose { tables?.entries?.remove(entry) }
    }
    DataTable(rows)
}

@Composable
private fun kilograms(grams: Long): String = stringResource(R.string.evaluations_kilograms, formatMilli(grams.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()))

@Composable
private fun apiaryName(id: UUID?, names: EvaluationNames): String =
    if (id == null) stringResource(R.string.evaluations_no_apiary) else names.apiaries[id] ?: stringResource(R.string.evaluations_deleted_apiary)

@Composable
private fun YieldSection(state: EvaluationsState, onShowAll: () -> Unit) = Section(stringResource(R.string.evaluations_yield)) {
    Text(stringResource(R.string.evaluations_yield_total, kilograms(state.yield.totalGrams)))
    state.yield.averagePerColonyGrams?.let { Text(stringResource(R.string.evaluations_yield_average, kilograms(it))) }
    if (state.yield.perApiary.isNotEmpty()) {
        val unnamed = stringResource(R.string.evaluations_no_apiary)
        // EV-02: the chart shows the strongest apiaries; the table below holds all.
        val perApiary = state.chartApiaries.map { (it.apiaryId?.let { id -> state.names.apiaries[id] } ?: unnamed) to it.grams }
        val apiaryTitle = if (state.yield.perApiary.size > state.chartApiaries.size) {
            stringResource(R.string.evaluations_yield_chart_top, state.chartApiaries.size)
        } else {
            stringResource(R.string.evaluations_yield_chart_apiaries)
        }
        Text(apiaryTitle, style = MaterialTheme.typography.labelMedium)
        BarChart(perApiary.map { BarGroup(it.first, listOf(it.second / 1000)) }, chartDescription(apiaryTitle, perApiary.map { it.first to kilograms(it.second) }))
        Table("yield-per-apiary", stringResource(R.string.evaluations_table_yield_per_apiary),
            listOf(listOf(stringResource(R.string.evaluations_apiary), stringResource(R.string.evaluations_colonies), stringResource(R.string.evaluations_kilograms_header), stringResource(R.string.evaluations_average))) +
                state.yield.perApiary.map { listOf(apiaryName(it.apiaryId, state.names), it.colonies.toString(), kilograms(it.grams), kilograms(it.averageGrams)) },
        )
        // EV-02: the best colonies; "Show all" shows the rest, the CSV always holds all.
        val deletedColony = stringResource(R.string.evaluations_deleted_colony)
        val deletedApiary = stringResource(R.string.evaluations_deleted_apiary)
        val header = listOf(stringResource(R.string.evaluations_colony), stringResource(R.string.evaluations_apiary), stringResource(R.string.evaluations_kilograms_header))
        val kilo = stringResource(R.string.evaluations_kilograms, "%s")
        val row = { c: de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyYield ->
            listOf(
                state.names.colonies[c.colonyId] ?: deletedColony,
                c.apiaryId?.let { state.names.apiaries[it] ?: deletedApiary } ?: unnamed,
                kilo.format(formatMilli(c.grams.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())),
            )
        }
        Table("yield-per-colony", stringResource(R.string.evaluations_table_yield_per_colony), listOf(header) + state.shownColonies.map(row), all = { listOf(header) + state.yield.perColony.map(row) })
        if (state.hiddenColonies > 0) {
            TextButton(onClick = onShowAll) { Text(pluralStringResource(R.plurals.evaluations_show_all_colonies, state.hiddenColonies, state.hiddenColonies)) }
        }
    }
    Text(stringResource(R.string.evaluations_yield_history), fontWeight = FontWeight.Bold)
    val historyTitle = stringResource(R.string.evaluations_yield_chart_years)
    Text(historyTitle, style = MaterialTheme.typography.labelMedium)
    val history = state.yieldHistory.toSortedMap()
    BarChart(history.map { (year, grams) -> BarGroup(year.toString(), listOf(grams / 1000)) }, chartDescription(historyTitle, history.map { (y, g) -> y.toString() to kilograms(g) }))
    Table("yield-history", stringResource(R.string.evaluations_table_yield_history), state.yieldHistory.toSortedMap(reverseOrder()).map { (year, grams) -> listOf(year.toString(), kilograms(grams)) })
}

@Composable
private fun WinterSection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_winter, state.year - 1, state.year)) {
    val winter = state.winter
    if (winter.intoWinter == 0) {
        Text(stringResource(R.string.evaluations_winter_none))
    } else {
        Text(stringResource(R.string.evaluations_winter_summary, winter.intoWinter, winter.losses, winter.lossPermille?.let(::formatPercent).orEmpty()))
        if (winter.merged > 0) Text(pluralStringResource(R.plurals.evaluations_winter_merged, winter.merged, winter.merged))
        Table("winter-per-apiary", stringResource(R.string.evaluations_table_winter_per_apiary),
            listOf(listOf(stringResource(R.string.evaluations_apiary), stringResource(R.string.evaluations_into_winter), stringResource(R.string.evaluations_losses), stringResource(R.string.evaluations_rate))) +
                winter.perApiary.map { listOf(apiaryName(it.apiaryId, state.names), it.intoWinter.toString(), it.losses.toString(), it.lossPermille?.let { p -> formatPercent(p) + " %" }.orEmpty()) },
        )
    }
    Text(stringResource(R.string.evaluations_winter_history), fontWeight = FontWeight.Bold)
    val winterTitle = stringResource(R.string.evaluations_winter_chart)
    Text(winterTitle, style = MaterialTheme.typography.labelMedium)
    val winters = state.winterSeries.toSortedMap()
    LineChart(
        winters.map { (year, rate) -> "${year - 1}/${year % 100}" to rate?.let { (it / 10).toLong() } },
        chartDescription(winterTitle, winters.map { (y, r) -> "${y - 1}/$y" to (r?.let { formatPercent(it) + " %" } ?: "–") }),
    )
    Table("winter-history", stringResource(R.string.evaluations_table_winter_history), state.winterSeries.toSortedMap(reverseOrder()).map { (year, rate) -> listOf("${year - 1}/$year", rate?.let { formatPercent(it) + " %" } ?: "–") })
}

@Composable
private fun TreatmentsSection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_treatments)) {
    if (state.treatments.isEmpty()) {
        Text(stringResource(R.string.evaluations_treatments_none))
    } else {
        Table("treatments", stringResource(R.string.evaluations_table_treatments),
            listOf(listOf(stringResource(R.string.evaluations_product), stringResource(R.string.evaluations_treatments_count), stringResource(R.string.evaluations_colonies), stringResource(R.string.evaluations_per_colony))) +
                state.treatments.map { listOf(it.product, it.treatments.toString(), it.colonies.toString(), stringResource(R.string.evaluations_decimal, it.perColony)) },
        )
    }
}

@Composable
private fun hoursText(minutes: Int): String = stringResource(R.string.evaluations_hours_value, minutes / 60, minutes % 60)

@Composable
private fun HoursSection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_hours)) {
    val hours = state.hours
    if (hours == null) {
        Text(stringResource(R.string.evaluations_hours_none))
        return@Section
    }
    Text(stringResource(R.string.evaluations_hours_total, hoursText(hours.totalMinutes)))
    Text(pluralStringResource(R.plurals.evaluations_hours_persons, hours.persons.size, hours.persons.size))
    val hoursTitle = stringResource(R.string.evaluations_hours_chart)
    Text(hoursTitle, style = MaterialTheme.typography.labelMedium)
    val activities = hours.perActivity.map { stringResource(it.first.labelRes()) to it.second }
    BarChart(activities.map { BarGroup(it.first.take(6), listOf(it.second / 60L)) }, chartDescription(hoursTitle, activities.map { it.first to hoursText(it.second) }))
    Table("hours-per-activity", stringResource(R.string.evaluations_table_hours_per_activity), listOf(listOf(stringResource(R.string.evaluations_activity), stringResource(R.string.evaluations_time))) + hours.perActivity.map { listOf(stringResource(it.first.labelRes()), hoursText(it.second)) })
    Table("hours-per-apiary", stringResource(R.string.evaluations_table_hours_per_apiary), listOf(listOf(stringResource(R.string.evaluations_apiary), stringResource(R.string.evaluations_time))) + hours.perApiary.map { listOf(apiaryName(it.first, state.names), hoursText(it.second)) })
    Text(stringResource(R.string.evaluations_hours_note), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun MoneySection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_money)) {
    val money = state.money ?: return@Section
    val locale = LocalConfiguration.current.locales[0]
    Text(stringResource(R.string.evaluations_money_totals, formatEuro(money.totals.incomeCents), formatEuro(money.totals.expenseCents), formatEuro(money.totals.resultCents)))
    Table("money-per-category", stringResource(R.string.evaluations_table_money_per_category),
        listOf(listOf(stringResource(R.string.evaluations_category), stringResource(R.string.evaluations_income), stringResource(R.string.evaluations_expenses))) +
            money.categories.map { listOf(stringResource(it.category.labelRes()), formatEuro(it.incomeCents), formatEuro(it.expenseCents)) },
    )
    val moneyTitle = stringResource(R.string.evaluations_money_chart)
    Text(moneyTitle, style = MaterialTheme.typography.labelMedium)
    val months = money.months.map { it.month.month.getDisplayName(TextStyle.NARROW, locale) to it }
    BarChart(
        months.map { (label, m) -> BarGroup(label, listOf(m.incomeCents / 100, m.expenseCents / 100)) },
        chartDescription(moneyTitle, months.map { (label, m) -> label to formatEuro(m.incomeCents) + " / " + formatEuro(m.expenseCents) }),
        series = listOf(stringResource(R.string.evaluations_income), stringResource(R.string.evaluations_expenses)),
    )
    Table("money-per-month", stringResource(R.string.evaluations_table_money_per_month),
        listOf(listOf(stringResource(R.string.evaluations_month), stringResource(R.string.evaluations_income), stringResource(R.string.evaluations_expenses))) +
            money.months.map { listOf(it.month.month.getDisplayName(TextStyle.SHORT, locale), formatEuro(it.incomeCents), formatEuro(it.expenseCents)) },
    )
}

@Composable
private fun CostSection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_cost)) {
    val cost = state.cost ?: return@Section
    Text(cost.centsPerKg?.let { stringResource(R.string.evaluations_cost_value, formatEuro(it)) } ?: "–")
    Text(stringResource(R.string.evaluations_cost_basis, formatEuro(cost.expensesCents), kilograms(cost.grams)), style = MaterialTheme.typography.bodySmall)
    Text(stringResource(R.string.evaluations_cost_note), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun SalesSection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_sales)) {
    val sales = state.sales ?: return@Section
    Text(stringResource(R.string.evaluations_sales_total, formatEuro(sales.totalCents)))
    Table("sales-per-product", stringResource(R.string.evaluations_table_sales_per_product),
        listOf(listOf(stringResource(R.string.evaluations_product), stringResource(R.string.evaluations_quantity), stringResource(R.string.evaluations_amount))) +
            sales.perProduct.map {
                val quantity = listOfNotNull(
                    pluralStringResource(R.plurals.evaluations_jars, it.jars, it.jars).takeIf { _ -> it.jars > 0 },
                    kilograms(it.grams).takeIf { _ -> it.grams > 0 },
                ).joinToString(" · ")
                listOf(state.names.products[it.productId] ?: stringResource(R.string.evaluations_deleted_product), quantity, formatEuro(it.amountCents))
            },
    )
    Table("sales-per-customer", stringResource(R.string.evaluations_table_sales_per_customer),
        listOf(listOf(stringResource(R.string.evaluations_customer), stringResource(R.string.evaluations_amount))) +
            sales.perCustomer.map { listOf(if (it.customerId == null) stringResource(R.string.evaluations_no_customer) else state.names.customers[it.customerId] ?: stringResource(R.string.evaluations_deleted_customer), formatEuro(it.amountCents)) },
    )
    Text(stringResource(R.string.evaluations_stock_today), fontWeight = FontWeight.Bold)
    val stock = state.stock.orEmpty()
    if (stock.isEmpty()) {
        Text(stringResource(R.string.evaluations_stock_none))
    } else {
        Table("honey-stock", stringResource(R.string.evaluations_table_honey_stock),
            listOf(listOf(stringResource(R.string.evaluations_batch), stringResource(R.string.evaluations_loose), stringResource(R.string.evaluations_jars_header))) +
                stock.map { s ->
                    listOf(
                        s.batch.code + (s.batch.honeyType?.let { " · $it" } ?: ""),
                        kilograms(s.looseGrams),
                        s.jars.toSortedMap(reverseOrder()).map { (size, n) -> "$n × $size g" }.joinToString(", ").ifEmpty { "–" },
                    )
                },
        )
    }
}

private fun ActivityType.labelRes(): Int = when (this) {
    ActivityType.INSPECTION -> R.string.evaluations_activity_inspection
    ActivityType.TREATMENT -> R.string.evaluations_activity_treatment
    ActivityType.HARVEST -> R.string.evaluations_activity_harvest
    ActivityType.HONEY_PROCESSING -> R.string.evaluations_activity_honey_processing
    ActivityType.FEEDING -> R.string.evaluations_activity_feeding
    ActivityType.APIARY_WORK -> R.string.evaluations_activity_apiary_work
    ActivityType.WORKSHOP -> R.string.evaluations_activity_workshop
    ActivityType.ADMINISTRATION -> R.string.evaluations_activity_administration
    ActivityType.OTHER -> R.string.evaluations_activity_other
}

private fun BookingCategory.labelRes(): Int = when (this) {
    BookingCategory.HONEY_SALES -> R.string.evaluations_category_honey_sales
    BookingCategory.COLONIES_QUEENS -> R.string.evaluations_category_colonies_queens
    BookingCategory.WAX -> R.string.evaluations_category_wax
    BookingCategory.SUBSIDIES -> R.string.evaluations_category_subsidies
    BookingCategory.OTHER_INCOME -> R.string.evaluations_category_other_income
    BookingCategory.MATERIAL -> R.string.evaluations_category_material
    BookingCategory.FEED -> R.string.evaluations_category_feed
    BookingCategory.TREATMENT -> R.string.evaluations_category_treatment
    BookingCategory.VEHICLE -> R.string.evaluations_category_vehicle
    BookingCategory.FEES -> R.string.evaluations_category_fees
    BookingCategory.OTHER_EXPENSE -> R.string.evaluations_category_other_expense
}

/** EV-09: what a screen reader says about a chart; the table next to it has the numbers. */
private fun chartDescription(title: String, values: List<Pair<String, String>>): String = title + ": " + values.joinToString("; ") { "${it.first} ${it.second}" }
