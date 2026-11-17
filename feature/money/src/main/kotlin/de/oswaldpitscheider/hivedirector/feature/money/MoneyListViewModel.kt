package de.oswaldpitscheider.hivedirector.feature.money

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.BookingSums
import de.oswaldpitscheider.hivedirector.core.model.calculation.BookingTotals
import de.oswaldpitscheider.hivedirector.core.model.repository.BookingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import de.oswaldpitscheider.hivedirector.core.model.calculation.ExportPeriod
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

/** MO-06: one row of the list. */
data class BookingRow(
    val id: UUID,
    val date: LocalDate,
    val type: BookingType,
    val category: BookingCategory,
    /** The name of the own subcategory; null without one or once it is deleted (MO-03). */
    val subcategory: String?,
    val description: String?,
    val amountCents: Long,
    /** MO-07: the sale this row is, a line of income of the category honey sales; null for a booking. */
    val saleId: UUID? = null,
) {
    val isSale: Boolean get() = saleId != null
}

data class MoneyListState(
    val loading: Boolean = true,
    val month: YearMonth,
    val canGoNext: Boolean = false,
    val type: BookingType? = null,
    val category: BookingCategory? = null,
    val rows: List<BookingRow> = emptyList(),
    /** The sums of the whole month, whatever the filter. */
    val sums: BookingSums = BookingSums(0, 0),
    /** Whether the month has any booking, so an empty filter can be told from an empty month. */
    val any: Boolean = false,
    /** BU-13: the business folder is not connected yet; the bookings stay on this phone until it is. */
    val folderMissing: Boolean = false,
    /** MO-09: the dialog that chooses the period of an export; null while none is open. */
    val export: ExportDialog? = null,
    val exporting: Boolean = false,
    /** MO-09: the finished file, handed to the share sheet once. */
    val shareAddress: String? = null,
    val exportFailed: Boolean = false,
)

/** MO-09: the kinds of period an export can have. */
enum class ExportKind { MONTH, QUARTER, YEAR, RANGE }

/** MO-09: the choice of the period; [anchor] is the month that was shown when the export started. */
data class ExportDialog(val kind: ExportKind, val anchor: YearMonth, val from: LocalDate, val to: LocalDate) {
    /** The period chosen, or null for two dates that end before they start. */
    val period: ExportPeriod?
        get() = when (kind) {
            ExportKind.MONTH -> ExportPeriod.month(anchor)
            ExportKind.QUARTER -> ExportPeriod.quarter(anchor)
            ExportKind.YEAR -> ExportPeriod.year(anchor.year)
            ExportKind.RANGE -> if (to.isBefore(from)) null else ExportPeriod(from, to)
        }
}

/** MO-06: the bookings of a month with the sums of income, expenses and result, filtered by type and category. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MoneyListViewModel @Inject constructor(
    private val bookings: BookingRepository,
    sales: SaleRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
    private val exporter: BookingExporter,
) : ViewModel() {

    private val current = YearMonth.from(clock.now().atZone(zones.zone()).toLocalDate())

    private data class Choice(val month: YearMonth, val type: BookingType? = null, val category: BookingCategory? = null)

    private val choice = MutableStateFlow(Choice(current))

    private data class ExportUi(val dialog: ExportDialog? = null, val exporting: Boolean = false, val shareAddress: String? = null, val failed: Boolean = false)

    private val exportUi = MutableStateFlow(ExportUi())

    /** The bookings and the sales of the chosen month (MO-06, MO-07). */
    private val monthData = choice.flatMapLatest { c -> combine(bookings.observeMonth(c.month), sales.observeMonth(c.month)) { b, s -> b to s } }

    val state: StateFlow<MoneyListState> = combine(
        choice,
        monthData,
        bookings.observeSubcategories(),
        settings.businessFolder,
        exportUi,
    ) { c, (month, monthSales), subcategories, folder, export ->
        val names = subcategories.associate { it.meta.id to it.name }
        // MO-07: a sale is income of honey sales; it shows when the filters let income and honey sales through.
        val salesShown = (c.type == null || c.type == BookingType.INCOME) && (c.category == null || c.category == BookingCategory.HONEY_SALES)
        val bookingRows = BookingTotals.list(month, c.type, c.category).map {
            BookingRow(it.meta.id, it.date, it.type, it.category, it.subcategoryId?.let(names::get), it.description, it.amountCents.toLong())
        }
        val saleRows = if (salesShown) {
            monthSales.map { BookingRow(it.sale.meta.id, it.sale.date, BookingType.INCOME, BookingCategory.HONEY_SALES, null, null, it.totalCents, saleId = it.sale.meta.id) }
        } else {
            emptyList()
        }
        val monthSums = BookingTotals.of(month)
        MoneyListState(
            loading = false,
            month = c.month,
            canGoNext = c.month.isBefore(current),
            type = c.type,
            category = c.category,
            rows = (bookingRows + saleRows).sortedByDescending { it.date },
            sums = BookingSums(monthSums.incomeCents + monthSales.sumOf { it.totalCents }, monthSums.expenseCents),
            any = month.isNotEmpty() || monthSales.isNotEmpty(),
            folderMissing = folder == null,
            export = export.dialog,
            exporting = export.exporting,
            shareAddress = export.shareAddress,
            exportFailed = export.failed,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MoneyListState(month = current))

    /** MO-09: opens the choice of the period, starting with the month that is shown. */
    fun startExport() {
        val month = choice.value.month
        exportUi.update { it.copy(dialog = ExportDialog(ExportKind.MONTH, month, month.atDay(1), month.atEndOfMonth())) }
    }

    fun setExportKind(kind: ExportKind) = exportUi.update { ui -> ui.copy(dialog = ui.dialog?.copy(kind = kind)) }

    fun setExportRange(from: LocalDate, to: LocalDate) = exportUi.update { ui -> ui.copy(dialog = ui.dialog?.copy(from = from, to = to)) }

    fun cancelExport() = exportUi.update { it.copy(dialog = null) }

    /** MO-09: writes the file of the chosen period; the share sheet gets it when it is done. */
    fun runExport() {
        val period = exportUi.value.dialog?.period ?: return
        exportUi.update { it.copy(exporting = true) }
        viewModelScope.launch {
            val address = exporter.export(period)
            exportUi.update { it.copy(dialog = null, exporting = false, shareAddress = address, failed = address == null) }
        }
    }

    /** The file went to the share sheet. */
    fun shared() = exportUi.update { it.copy(shareAddress = null) }

    fun exportFailedShown() = exportUi.update { it.copy(failed = false) }

    fun previous() = choice.update { it.copy(month = it.month.minusMonths(1)) }

    fun next() = choice.update { if (it.month.isBefore(current)) it.copy(month = it.month.plusMonths(1)) else it }

    /** A category of the other type is dropped (MO-06). */
    fun setType(type: BookingType?) = choice.update { it.copy(type = type, category = it.category?.takeIf { c -> type == null || c.type == type }) }

    fun setCategory(category: BookingCategory?) = choice.update { it.copy(category = category, type = category?.type ?: it.type) }
}
