package de.oswaldpitscheider.hivedirector.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.evaluations.evaluationsEntries
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchDetailRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.FillingEditRoute
import de.oswaldpitscheider.hivedirector.feature.logbook.logbookEntries
import de.oswaldpitscheider.hivedirector.feature.money.moneyEntries
import de.oswaldpitscheider.hivedirector.feature.sales.SaleEditRoute
import de.oswaldpitscheider.hivedirector.feature.sales.salesEntries
import de.oswaldpitscheider.hivedirector.feature.scanner.PhotoCaptureRoute
import de.oswaldpitscheider.hivedirector.feature.stock.stockEntries
import de.oswaldpitscheider.hivedirector.feature.sync.SyncRoute
import de.oswaldpitscheider.hivedirector.feature.time.timeEntries

/** The routes of the business area: time, logbook, money, sales, stock and evaluations (BU-02). */
internal fun EntryProviderScope<NavKey>.businessAreaEntries(backStack: AppBackStack) {
    timeEntries(navigate = backStack::navigate, back = { backStack.back() })
    logbookEntries(navigate = backStack::navigate, back = { backStack.back() })
    moneyEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        openSync = { backStack.navigate(SyncRoute) },
        takePhoto = { backStack.navigate(PhotoCaptureRoute(it)) },
        openSale = { backStack.navigate(SaleEditRoute(it)) },
    )
    salesEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        // SA-11, SA-08: from the stock of a batch to the batch and its fillings in the honey harvest.
        openHarvestBatch = { backStack.navigate(BatchDetailRoute(it)) },
        openFilling = { batchId, fillingId -> backStack.navigate(FillingEditRoute(batchId, fillingId)) },
    )
    stockEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        // ST-11: a tap on a filling in the history of an item opens that filling.
        openFilling = { batchId, fillingId -> backStack.navigate(FillingEditRoute(batchId, fillingId)) },
    )
    evaluationsEntries(back = { backStack.back() }, openSync = { backStack.navigate(SyncRoute) })
    entry<BusinessRoute> { BusinessStartRoute(onOpen = backStack::navigate) }
}
