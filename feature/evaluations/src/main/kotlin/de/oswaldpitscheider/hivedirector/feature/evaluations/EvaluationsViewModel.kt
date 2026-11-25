package de.oswaldpitscheider.hivedirector.feature.evaluations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiaryYield
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyYield
import de.oswaldpitscheider.hivedirector.core.model.calculation.CostPerKg
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.calculation.LocationIndex
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyStock
import de.oswaldpitscheider.hivedirector.core.model.calculation.Hours
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoursFigures
import de.oswaldpitscheider.hivedirector.core.model.calculation.MoneyFigures
import de.oswaldpitscheider.hivedirector.core.model.calculation.ProductTreatments
import de.oswaldpitscheider.hivedirector.core.model.calculation.SalesFigures
import de.oswaldpitscheider.hivedirector.core.model.calculation.TreatmentFigures
import de.oswaldpitscheider.hivedirector.core.model.calculation.Winter
import de.oswaldpitscheider.hivedirector.core.model.calculation.WinterFigures
import de.oswaldpitscheider.hivedirector.core.model.calculation.Yield
import de.oswaldpitscheider.hivedirector.core.model.calculation.YieldFigures
import de.oswaldpitscheider.hivedirector.core.model.calculation.YearMoney
import de.oswaldpitscheider.hivedirector.core.model.calculation.YearSales
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.BookingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** EV-02, EV-03: how many years the charts over the years cover. */
internal const val YEARS_SHOWN = 5

/** EV-02: the table per colony shows this many colonies until all are asked for. */
internal const val TOP_COLONIES = 20

/** EV-02: the bar chart per apiary shows this many apiaries; the table holds all. */
internal const val CHART_APIARIES = 10

/** Names of what the figures refer to; a missing name is a deleted record. */
data class EvaluationNames(
    val colonies: Map<UUID, String> = emptyMap(),
    val apiaries: Map<UUID, String> = emptyMap(),
    val products: Map<UUID, String> = emptyMap(),
    val customers: Map<UUID, String> = emptyMap(),
)

data class EvaluationsState(
    val loading: Boolean = true,
    val year: Int,
    /** EV-01: the current year and every earlier year with records, the newest first. */
    val years: List<Int> = emptyList(),
    /** EV-01: the filter; null for all apiaries. */
    val apiaryId: UUID? = null,
    val apiaries: List<Pair<UUID, String>> = emptyList(),
    val names: EvaluationNames = EvaluationNames(),
    val yield: Yield = Yield(0, emptyList(), emptyList()),
    val yieldHistory: Map<Int, Long> = emptyMap(),
    val winter: Winter = Winter(0, 0, 0, emptyList()),
    /** Loss rate per thousand of the winters of the last years; null for a winter without colonies. */
    val winterSeries: Map<Int, Int?> = emptyMap(),
    val treatments: List<ProductTreatments> = emptyList(),
    /** EV-11: null while no working hours are recorded at all. */
    val hours: Hours? = null,
    /** EV-11: the business folder is not connected, so money, cost and sales are not shown. */
    val folderMissing: Boolean = true,
    val money: YearMoney? = null,
    val cost: CostPerKg? = null,
    val sales: YearSales? = null,
    /** EV-08: the honey stock of today. */
    val stock: List<BatchStock>? = null,
    /** EV-02: the table per colony shows all colonies, not only the best [TOP_COLONIES]. */
    val showAllColonies: Boolean = false,
) {
    /** EV-02: the colonies of the table, the best first. */
    val shownColonies: List<ColonyYield> get() = if (showAllColonies) yield.perColony else yield.perColony.take(TOP_COLONIES)

    val hiddenColonies: Int get() = yield.perColony.size - shownColonies.size

    /** EV-02: the apiaries of the bar chart, the best first. */
    val chartApiaries: List<ApiaryYield> get() = yield.perApiary.take(CHART_APIARIES)
}

private data class Choice(val year: Int, val apiaryId: UUID?, val showAllColonies: Boolean = false)

private class BeeData(
    val colonies: List<Colony>,
    val placements: List<ColonyPlacement>,
    val stays: List<HiveStay>,
    val apiaries: List<Apiary>,
    val colonyNames: Map<UUID, String>,
)

private class HarvestData(
    val batches: List<HarvestBatch>,
    val entries: List<HarvestEntry>,
    val extractions: List<HarvestExtraction>,
    val treatments: List<Treatment>,
    val times: List<TimeEntry>,
)

private class BusinessData(
    val bookings: List<Booking>,
    val sales: List<SaleWithLines>,
    val productNames: Map<UUID, String>,
    val customerNames: Map<UUID, String>,
    val stocks: List<BatchStock>,
    val folderConnected: Boolean,
)

/** EV-01 to EV-11: the key figures of a year, calculated on the computation dispatcher; they only read records. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class EvaluationsViewModel @Inject constructor(
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
    harvest: HarvestRepository,
    extractions: HarvestExtractionRepository,
    treatments: TreatmentRepository,
    times: TimeEntryRepository,
    bookings: BookingRepository,
    sales: SaleRepository,
    products: ProductRepository,
    customers: CustomerRepository,
    honey: HoneyStockRepository,
    settings: SettingsRepository,
    private val log: ErrorLog,
    private val clock: Clock,
    zones: TimeZoneProvider,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {

    private val current = clock.now().atZone(zones.zone()).year
    private val choice = MutableStateFlow(Choice(current, null))

    private val bees = combine(
        colonies.observeAll(), colonies.observeAllPlacements(), hives.observeAllStays(), apiaries.observeAll(), colonies.observeDisplayNames(), ::BeeData,
    )

    private val business = combine(
        combine(bookings.observeAll(), sales.observeAll(), ::Pair),
        combine(products.observeAll(), customers.observeAll()) { p, c -> p.associate { it.meta.id to it.name } to c.associate { it.meta.id to it.name } },
        combine(honey.observeAll(), settings.businessFolder) { stocks, folder -> stocks to (folder != null) },
    ) { (b, s), (p, c), (stocks, folder) -> BusinessData(b, s, p, c, stocks, folder) }

    val state: StateFlow<EvaluationsState> = choice.flatMapLatest { picked ->
        val harvested = combine(
            harvest.observeBatches(), harvest.observeAllEntries(), extractions.observeAll(), treatments.observeAll(),
            times.observeBetween(LocalDate.of(picked.year, 1, 1), LocalDate.of(picked.year, 12, 31)), ::HarvestData,
        )
        combine(bees, harvested, business) { b, h, biz -> calculate(picked, b, h, biz) }
    }.flowOn(computation).stateIn(viewModelScope, SharingStarted.Eagerly, EvaluationsState(year = current, years = listOf(current)))

    fun setYear(year: Int) = choice.update { it.copy(year = year) }

    fun setApiary(apiaryId: UUID?) = choice.update { it.copy(apiaryId = apiaryId) }

    /** EV-02: the table per colony shows every colony. */
    fun showAllColonies() = choice.update { it.copy(showAllColonies = true) }

    /** EV-10: a table went to the share sheet; the log gets a step without content. */
    fun csvShared() = log.step(Steps.EVALUATION_SHARED)

    /** EV-10: the file of a table could not be written. */
    fun csvFailed(error: Throwable) = log.error(ErrorArea.EVALUATIONS, error)

    private fun calculate(picked: Choice, bees: BeeData, harvest: HarvestData, business: BusinessData): EvaluationsState {
        val year = picked.year
        val filter = picked.apiaryId
        val range = (current - YEARS_SHOWN + 1)..current
        val allYield = YieldFigures.of(year, harvest.batches, harvest.entries, bees.placements, bees.stays)
        val yield = if (filter == null) allYield else {
            val colonyRows = allYield.perColony.filter { it.apiaryId == filter }
            Yield(colonyRows.sumOf { it.grams }, colonyRows, allYield.perApiary.filter { it.apiaryId == filter })
        }
        val winter = WinterFigures.of(year, bees.colonies, bees.placements, bees.stays).let { w ->
            if (filter == null) w else w.perApiary.filter { it.apiaryId == filter }.let { rows ->
                Winter(rows.sumOf { it.intoWinter }, rows.sumOf { it.losses }, rows.sumOf { it.merged }, rows)
            }
        }
        val index = LocationIndex(bees.placements, bees.stays)
        val hours = harvest.times.takeIf { it.isNotEmpty() }?.let {
            HoursFigures.of(year, it) { colony, date -> index.apiaryOfColony(colony, date) }
        }?.let { h -> if (filter == null) h else h.copy(perApiary = h.perApiary.filter { it.first == filter }) }
        val folder = business.folderConnected
        // EV-01: every year that has records can be chosen, not only the last ones.
        val years = (
            harvest.batches.map { it.date.year } + harvest.treatments.map { it.date.year } + bees.placements.map { it.from.year } +
                business.bookings.map { it.date.year } + business.sales.map { it.sale.date.year } + current
            ).filter { it <= current }.distinct().sortedDescending()
        return EvaluationsState(
            loading = false,
            year = year,
            years = years,
            apiaryId = filter,
            apiaries = bees.apiaries.map { it.meta.id to it.name }.sortedBy { it.second.lowercase() },
            names = EvaluationNames(bees.colonyNames, bees.apiaries.associate { it.meta.id to it.name }, business.productNames, business.customerNames),
            yield = yield,
            yieldHistory = YieldFigures.totalsByYear(range, harvest.batches, harvest.entries),
            winter = winter,
            winterSeries = WinterFigures.series(range, bees.colonies, bees.placements, bees.stays),
            treatments = TreatmentFigures.of(year, harvest.treatments),
            hours = hours,
            folderMissing = !folder,
            money = if (folder) MoneyFigures.of(year, business.bookings, business.sales) else null,
            cost = if (folder) CostPerKg.of(year, business.bookings, harvest.batches, harvest.entries, harvest.extractions) else null,
            sales = if (folder) SalesFigures.of(year, business.sales) else null,
            stock = if (folder) HoneyStock.listed(business.stocks, clock.now()) else null,
            showAllColonies = picked.showAllColonies,
        )
    }
}

