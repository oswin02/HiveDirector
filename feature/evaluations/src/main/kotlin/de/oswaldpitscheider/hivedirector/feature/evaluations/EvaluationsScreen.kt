package de.oswaldpitscheider.hivedirector.feature.evaluations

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
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.format.formatMilli
import de.oswaldpitscheider.hivedirector.core.ui.format.formatPercent
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.format.TextStyle
import java.util.Locale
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
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DropdownField(
                label = stringResource(R.string.evaluations_year),
                options = state.years.map { it to it.toString() },
                selected = state.year,
                onSelect = viewModel::setYear,
            )
            if (state.apiaries.isNotEmpty()) {
                DropdownField(
                    label = stringResource(R.string.evaluations_apiary),
                    options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.evaluations_all_apiaries)) + state.apiaries,
                    selected = state.apiaryId,
                    onSelect = viewModel::setApiary,
                )
            }
            YieldSection(state)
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
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    HorizontalDivider()
    Text(title, style = MaterialTheme.typography.titleMedium)
    content()
}

/** A table of text rows; the first row is the header. */
@Composable
private fun Table(rows: List<List<String>>) {
    rows.forEachIndexed { index, row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEachIndexed { column, text ->
                Text(
                    text,
                    modifier = Modifier.weight(if (column == 0) 2f else 1f),
                    fontWeight = if (index == 0) FontWeight.Bold else null,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun kilograms(grams: Long): String = stringResource(R.string.evaluations_kilograms, formatMilli(grams.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()))

@Composable
private fun apiaryName(id: UUID?, names: EvaluationNames): String =
    if (id == null) stringResource(R.string.evaluations_no_apiary) else names.apiaries[id] ?: stringResource(R.string.evaluations_deleted_apiary)

@Composable
private fun YieldSection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_yield)) {
    Text(stringResource(R.string.evaluations_yield_total, kilograms(state.yield.totalGrams)))
    state.yield.averagePerColonyGrams?.let { Text(stringResource(R.string.evaluations_yield_average, kilograms(it))) }
    if (state.yield.perApiary.isNotEmpty()) {
        Table(
            listOf(listOf(stringResource(R.string.evaluations_apiary), stringResource(R.string.evaluations_colonies), stringResource(R.string.evaluations_kilograms_header), stringResource(R.string.evaluations_average))) +
                state.yield.perApiary.map { listOf(apiaryName(it.apiaryId, state.names), it.colonies.toString(), kilograms(it.grams), kilograms(it.averageGrams)) },
        )
        Table(
            listOf(listOf(stringResource(R.string.evaluations_colony), stringResource(R.string.evaluations_apiary), stringResource(R.string.evaluations_kilograms_header))) +
                state.yield.perColony.map { listOf(state.names.colonies[it.colonyId] ?: stringResource(R.string.evaluations_deleted_colony), apiaryName(it.apiaryId, state.names), kilograms(it.grams)) },
        )
    }
    Text(stringResource(R.string.evaluations_yield_history), fontWeight = FontWeight.Bold)
    Table(state.yieldHistory.toSortedMap(reverseOrder()).map { (year, grams) -> listOf(year.toString(), kilograms(grams)) })
}

@Composable
private fun WinterSection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_winter, state.year - 1, state.year)) {
    val winter = state.winter
    if (winter.intoWinter == 0) {
        Text(stringResource(R.string.evaluations_winter_none))
    } else {
        Text(stringResource(R.string.evaluations_winter_summary, winter.intoWinter, winter.losses, winter.lossPermille?.let(::formatPercent).orEmpty()))
        if (winter.merged > 0) Text(pluralStringResource(R.plurals.evaluations_winter_merged, winter.merged, winter.merged))
        Table(
            listOf(listOf(stringResource(R.string.evaluations_apiary), stringResource(R.string.evaluations_into_winter), stringResource(R.string.evaluations_losses), stringResource(R.string.evaluations_rate))) +
                winter.perApiary.map { listOf(apiaryName(it.apiaryId, state.names), it.intoWinter.toString(), it.losses.toString(), it.lossPermille?.let { p -> formatPercent(p) + " %" }.orEmpty()) },
        )
    }
    Text(stringResource(R.string.evaluations_winter_history), fontWeight = FontWeight.Bold)
    Table(state.winterSeries.toSortedMap(reverseOrder()).map { (year, rate) -> listOf("${year - 1}/$year", rate?.let { formatPercent(it) + " %" } ?: "–") })
}

@Composable
private fun TreatmentsSection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_treatments)) {
    if (state.treatments.isEmpty()) {
        Text(stringResource(R.string.evaluations_treatments_none))
    } else {
        Table(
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
    Table(listOf(listOf(stringResource(R.string.evaluations_activity), stringResource(R.string.evaluations_time))) + hours.perActivity.map { listOf(stringResource(it.first.labelRes()), hoursText(it.second)) })
    Table(listOf(listOf(stringResource(R.string.evaluations_apiary), stringResource(R.string.evaluations_time))) + hours.perApiary.map { listOf(apiaryName(it.first, state.names), hoursText(it.second)) })
    Text(stringResource(R.string.evaluations_hours_note), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun MoneySection(state: EvaluationsState) = Section(stringResource(R.string.evaluations_money)) {
    val money = state.money ?: return@Section
    val locale = LocalConfiguration.current.locales[0]
    Text(stringResource(R.string.evaluations_money_totals, formatEuro(money.totals.incomeCents), formatEuro(money.totals.expenseCents), formatEuro(money.totals.resultCents)))
    Table(
        listOf(listOf(stringResource(R.string.evaluations_category), stringResource(R.string.evaluations_income), stringResource(R.string.evaluations_expenses))) +
            money.categories.map { listOf(stringResource(it.category.labelRes()), formatEuro(it.incomeCents), formatEuro(it.expenseCents)) },
    )
    Table(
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
    Table(
        listOf(listOf(stringResource(R.string.evaluations_product), stringResource(R.string.evaluations_quantity), stringResource(R.string.evaluations_amount))) +
            sales.perProduct.map {
                val quantity = listOfNotNull(
                    pluralStringResource(R.plurals.evaluations_jars, it.jars, it.jars).takeIf { _ -> it.jars > 0 },
                    kilograms(it.grams).takeIf { _ -> it.grams > 0 },
                ).joinToString(" · ")
                listOf(state.names.products[it.productId] ?: stringResource(R.string.evaluations_deleted_product), quantity, formatEuro(it.amountCents))
            },
    )
    Table(
        listOf(listOf(stringResource(R.string.evaluations_customer), stringResource(R.string.evaluations_amount))) +
            sales.perCustomer.map { listOf(if (it.customerId == null) stringResource(R.string.evaluations_no_customer) else state.names.customers[it.customerId] ?: stringResource(R.string.evaluations_deleted_customer), formatEuro(it.amountCents)) },
    )
    Text(stringResource(R.string.evaluations_stock_today), fontWeight = FontWeight.Bold)
    val stock = state.stock.orEmpty()
    if (stock.isEmpty()) {
        Text(stringResource(R.string.evaluations_stock_none))
    } else {
        Table(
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
    ActivityType.INSPECTION -> R.string.activity_inspection
    ActivityType.TREATMENT -> R.string.activity_treatment
    ActivityType.HARVEST -> R.string.activity_harvest
    ActivityType.HONEY_PROCESSING -> R.string.activity_honey_processing
    ActivityType.FEEDING -> R.string.activity_feeding
    ActivityType.APIARY_WORK -> R.string.activity_apiary_work
    ActivityType.WORKSHOP -> R.string.activity_workshop
    ActivityType.ADMINISTRATION -> R.string.activity_administration
    ActivityType.OTHER -> R.string.activity_other
}

private fun BookingCategory.labelRes(): Int = when (this) {
    BookingCategory.HONEY_SALES -> R.string.category_honey_sales
    BookingCategory.COLONIES_QUEENS -> R.string.category_colonies_queens
    BookingCategory.WAX -> R.string.category_wax
    BookingCategory.SUBSIDIES -> R.string.category_subsidies
    BookingCategory.OTHER_INCOME -> R.string.category_other_income
    BookingCategory.MATERIAL -> R.string.category_material
    BookingCategory.FEED -> R.string.category_feed
    BookingCategory.TREATMENT -> R.string.category_treatment
    BookingCategory.VEHICLE -> R.string.category_vehicle
    BookingCategory.FEES -> R.string.category_fees
    BookingCategory.OTHER_EXPENSE -> R.string.category_other_expense
}
