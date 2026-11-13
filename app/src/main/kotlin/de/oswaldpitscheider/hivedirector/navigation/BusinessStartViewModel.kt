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
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** A module of the business area on its start page. */
data class BusinessEntry(@param:StringRes val title: Int, val route: NavKey)

sealed interface BusinessStartState {
    /** The gate is open: the preview note and the modules. */
    data class Open(val entries: List<BusinessEntry>) : BusinessStartState

    /** The gate is closed: only the page about the subscription (BU-02). */
    data object Locked : BusinessStartState
}

/** The start page of the area Business (BU-01, BU-02). */
@HiltViewModel
class BusinessStartViewModel @Inject constructor(premium: PremiumAccess) : ViewModel() {
    val state: Flow<BusinessStartState> = premium.open.map { open ->
        if (open) BusinessStartState.Open(BusinessEntries.all) else BusinessStartState.Locked
    }
}

/** The modules of the business area, in order; Time (TT) and Logbook (VL). */
object BusinessEntries {
    val all: List<BusinessEntry> = listOf(BusinessEntry(R.string.business_time, TimeRoute), BusinessEntry(R.string.business_logbook, LogbookRoute))
}
