package de.oswaldpitscheider.hivedirector.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import de.oswaldpitscheider.hivedirector.feature.harvest.harvestEntries
import de.oswaldpitscheider.hivedirector.feature.labels.ContainerLabelsRoute
import de.oswaldpitscheider.hivedirector.feature.register.registerEntries
import de.oswaldpitscheider.hivedirector.feature.reminders.TaskEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.TreatmentEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.subject.SubjectTasks
import de.oswaldpitscheider.hivedirector.feature.sales.BatchSalesRoute
import de.oswaldpitscheider.hivedirector.feature.sales.BatchStockLink
import de.oswaldpitscheider.hivedirector.feature.scanner.PhotoCaptureRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanContainerPickRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanRemovalRoute
import de.oswaldpitscheider.hivedirector.feature.stock.FillingItemChoice
import de.oswaldpitscheider.hivedirector.feature.sync.SyncRoute

/** The routes of the honey harvest and the treatment register. */
internal fun EntryProviderScope<NavKey>.harvestAreaEntries(backStack: AppBackStack) {
    harvestEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        scanRemovals = { backStack.navigate(ScanRemovalRoute) },
        printContainerLabels = { backStack.navigate(ContainerLabelsRoute(it)) },
        // ST-06: the stock choice sits in the filling form, but only while the business area is open (BU-02, BU-03).
        fillingItems = { items, onChange, isNew -> ExtendedOnly { FillingItemChoice(items, onChange, isNew) } },
        // SA-11: the stock and sales of a batch, only while the business area is open (BU-02, BU-03).
        batchBusinessLink = { batchId -> ExtendedOnly { BatchStockLink(batchId) { backStack.navigate(BatchSalesRoute(it)) } } },
        scanContainer = { backStack.navigate(ScanContainerPickRoute) },
        containerTasks = { containerId ->
            val subject = TaskSubject.Container(containerId)
            SubjectTasks(
                subject,
                onOpenTask = { backStack.navigate(TaskEditRoute(it)) },
                onAddTask = { backStack.navigate(TaskEditRoute(null, subject)) },
            )
        },
        takePhoto = { backStack.navigate(PhotoCaptureRoute(it)) },
        openSync = { backStack.navigate(SyncRoute) },
    )
    registerEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        openTreatment = { backStack.navigate(TreatmentEditRoute(it.colonyId, it.meta.id)) },
        takePhoto = { backStack.navigate(PhotoCaptureRoute(it)) },
        openSync = { backStack.navigate(SyncRoute) },
    )
}
