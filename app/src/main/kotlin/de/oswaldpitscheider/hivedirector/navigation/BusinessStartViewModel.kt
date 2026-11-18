package de.oswaldpitscheider.hivedirector.navigation

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.model.PremiumAccess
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

sealed interface BusinessStartState {
    /**
     * The gate is open: the preview note, the modules, a hint while the business folder is not connected ([folderMissing], BU-13)
     * and after 14 days without a sync of it (BU-15).
     */
    data class Open(
        val entries: List<BusinessEntry>,
        val folderHint: BusinessFolderHint? = null,
        val lowStock: Int = 0,
        val folderMissing: Boolean = false,
    ) : BusinessStartState

    /** The gate is closed: only the page about the subscription (BU-02). */
    data object Locked : BusinessStartState
}

/** The start page of the area Business (BU-01, BU-02, BU-13, BU-15). */
@HiltViewModel
class BusinessStartViewModel @Inject constructor(
    premium: PremiumAccess,
    settings: SettingsRepository,
    clock: Clock,
    stock: StockRepository,
) : ViewModel() {
    val state: Flow<BusinessStartState> = combine(
        premium.open,
        settings.businessFolder,
        settings.lastBusinessSync,
        stock.observeSummaries().map { list -> list.count { it.low } },
    ) { open, folder, lastSync, lowStock ->
        if (open) {
            BusinessStartState.Open(
                BusinessEntries.all,
                BusinessFolderHint.of(connected = folder != null, lastSync = lastSync, now = clock.now()),
                lowStock,
                folderMissing = folder == null,
            )
        } else {
            BusinessStartState.Locked
        }
    }
}

/** The modules of the business area, in order; Time (TT), Logbook (VL), Income and expenses (MO), Sales (SA) and Stock (ST). */
object BusinessEntries {
    val all: List<BusinessEntry> = listOf(
        BusinessEntry(R.string.business_time, TimeRoute),
        BusinessEntry(R.string.business_logbook, LogbookRoute),
        BusinessEntry(R.string.business_money, MoneyRoute),
        BusinessEntry(R.string.business_sales, SalesRoute),
        BusinessEntry(R.string.business_stock, StockRoute()),
        BusinessEntry(R.string.business_evaluations, EvaluationsRoute),
    )
}

/** BU-02: whether the business area may be used and changed, for parts of the business area that sit inside bees screens. */
@HiltViewModel
class BusinessGateViewModel @Inject constructor(premium: PremiumAccess) : ViewModel() {
    val open: StateFlow<Boolean> = premium.open.stateIn(viewModelScope, SharingStarted.Eagerly, false)
}
