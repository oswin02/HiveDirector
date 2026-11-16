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
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    val amountCents: Int,
)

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
)

/** MO-06: the bookings of a month with the sums of income, expenses and result, filtered by type and category. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MoneyListViewModel @Inject constructor(
    private val bookings: BookingRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    private val current = YearMonth.from(clock.now().atZone(zones.zone()).toLocalDate())

    private data class Choice(val month: YearMonth, val type: BookingType? = null, val category: BookingCategory? = null)

    private val choice = MutableStateFlow(Choice(current))

    val state: StateFlow<MoneyListState> = combine(
        choice,
        choice.flatMapLatest { bookings.observeMonth(it.month) },
        bookings.observeSubcategories(),
        settings.businessFolder,
    ) { c, month, subcategories, folder ->
        val names = subcategories.associate { it.meta.id to it.name }
        MoneyListState(
            loading = false,
            month = c.month,
            canGoNext = c.month.isBefore(current),
            type = c.type,
            category = c.category,
            rows = BookingTotals.list(month, c.type, c.category).map {
                BookingRow(it.meta.id, it.date, it.type, it.category, it.subcategoryId?.let(names::get), it.description, it.amountCents)
            },
            sums = BookingTotals.of(month),
            any = month.isNotEmpty(),
            folderMissing = folder == null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MoneyListState(month = current))

    fun previous() = choice.update { it.copy(month = it.month.minusMonths(1)) }

    fun next() = choice.update { if (it.month.isBefore(current)) it.copy(month = it.month.plusMonths(1)) else it }

    /** A category of the other type is dropped (MO-06). */
    fun setType(type: BookingType?) = choice.update { it.copy(type = type, category = it.category?.takeIf { c -> type == null || c.type == type }) }

    fun setCategory(category: BookingCategory?) = choice.update { it.copy(category = category, type = category?.type ?: it.type) }
}
