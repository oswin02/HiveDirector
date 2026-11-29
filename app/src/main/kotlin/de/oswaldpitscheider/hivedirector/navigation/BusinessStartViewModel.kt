package de.oswaldpitscheider.hivedirector.navigation

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.feature.logbook.LogbookRoute
import de.oswaldpitscheider.hivedirector.feature.time.TimeRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import androidx.lifecycle.viewModelScope
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.feature.money.MoneyRoute
import de.oswaldpitscheider.hivedirector.feature.evaluations.EvaluationsRoute
import de.oswaldpitscheider.hivedirector.feature.sales.SalesRoute
import de.oswaldpitscheider.hivedirector.feature.stock.StockRoute
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.BusinessFolderHint
import javax.inject.Inject

/** A module of the business area on its start page. */
data class BusinessEntry(@param:StringRes val title: Int, val route: NavKey)

/**
 * The start page of the area Business: the modules, a hint while the business folder is not connected ([folderMissing],
 * BU-13) and after 14 days without a sync of it (BU-15), and the items at or below their minimum (ST-10).
 */
data class BusinessStartState(
    val entries: List<BusinessEntry>,
    val folderHint: BusinessFolderHint? = null,
    val lowStock: Int = 0,
    val folderMissing: Boolean = false,
)

/** The start page of the area Business (BU-01, BU-13, BU-15); the area shows only in the extended view (BU-02). */
@HiltViewModel
class BusinessStartViewModel @Inject constructor(
    settings: SettingsRepository,
    clock: Clock,
    stock: StockRepository,
) : ViewModel() {
    val state: Flow<BusinessStartState> = combine(
        settings.businessFolder,
        settings.lastBusinessSync,
        stock.observeSummaries().map { list -> list.count { it.low } },
    ) { folder, lastSync, lowStock ->
        BusinessStartState(
            BusinessEntries.all,
            BusinessFolderHint.of(connected = folder != null, lastSync = lastSync, now = clock.now()),
            lowStock,
            folderMissing = folder == null,
        )
    }
}

/** The modules of the business area, in order; Time (TT), Logbook (VL), Income and expenses (MO), Sales (SA) and Stock (ST). */
object BusinessEntries {
    val all: List<BusinessEntry> = listOf(
        BusinessEntry(R.string.app_business_time, TimeRoute),
        BusinessEntry(R.string.app_business_logbook, LogbookRoute),
        BusinessEntry(R.string.app_business_money, MoneyRoute),
        BusinessEntry(R.string.app_business_sales, SalesRoute),
        BusinessEntry(R.string.app_business_stock, StockRoute()),
        BusinessEntry(R.string.app_business_evaluations, EvaluationsRoute),
    )
}

/** BU-02, QN-17: whether this device shows the extended view, for parts of the business area that sit inside bees screens. */
@HiltViewModel
class ExtendedViewViewModel @Inject constructor(view: ViewMode) : ViewModel() {
    val extended: StateFlow<Boolean> = view.extended.stateIn(viewModelScope, SharingStarted.Eagerly, false)
}
