package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.feature.rearing.RearingSeriesLink
import de.oswaldpitscheider.hivedirector.feature.rearing.RearingSeriesRoute
import de.oswaldpitscheider.hivedirector.feature.rearing.HiveRearingSeries
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import de.oswaldpitscheider.hivedirector.feature.formation.ColonyFormationRoute
import de.oswaldpitscheider.hivedirector.feature.formation.formationEntries
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchDetailRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchEditRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.RemovalEditRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.HarvestHistoryRow
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.HarvestRemovalHistoryRow
import de.oswaldpitscheider.hivedirector.feature.hives.ApiaryColoniesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyDetailRoute
import de.oswaldpitscheider.hivedirector.feature.hives.HiveDetailRoute
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.rememberNavigate
import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyDetailSlots
import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyHistoryRows
import de.oswaldpitscheider.hivedirector.feature.hives.colony.SelectingActions
import de.oswaldpitscheider.hivedirector.feature.hives.hivesEntries
import de.oswaldpitscheider.hivedirector.feature.inspections.CombChangeEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.FeedingEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.InspectionEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.combs.CombChangeHistoryRow
import de.oswaldpitscheider.hivedirector.feature.inspections.feeding.FeedingHistoryRow
import de.oswaldpitscheider.hivedirector.feature.inspections.history.InspectionHistoryRow
import de.oswaldpitscheider.hivedirector.feature.inspections.inspectionsEntries
import de.oswaldpitscheider.hivedirector.feature.labels.LabelExportRoute
import de.oswaldpitscheider.hivedirector.feature.labels.labelsEntries
import de.oswaldpitscheider.hivedirector.feature.map.ApiaryMapRoute
import de.oswaldpitscheider.hivedirector.feature.map.PickPositionRoute
import de.oswaldpitscheider.hivedirector.feature.map.mapEntries
import de.oswaldpitscheider.hivedirector.feature.queens.QueenRoute
import de.oswaldpitscheider.hivedirector.feature.queens.queensEntries
import de.oswaldpitscheider.hivedirector.feature.rearing.rearingEntries
import de.oswaldpitscheider.hivedirector.feature.reminders.BatchTaskRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.BatchTreatmentRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.TaskEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.TreatmentEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.ColonyTasks
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.ColonyWithdrawalNotice
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.TreatmentHistoryRow
import de.oswaldpitscheider.hivedirector.feature.reminders.subject.SubjectTasks
import de.oswaldpitscheider.hivedirector.feature.scanner.PhotoCaptureRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanMoveRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanNavigation
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanPickRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanRemovalRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanSelectRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanTemplateRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.scannerEntries
import de.oswaldpitscheider.hivedirector.feature.sync.SyncRoute
import de.oswaldpitscheider.hivedirector.feature.templates.BatchTemplateRoute

/** The routes of the areas Bees and Breeding: apiaries, colonies and hives with their map, scanner and labels, inspections, queens and colony formation. */
internal fun EntryProviderScope<NavKey>.beesAreaEntries(backStack: AppBackStack, selected: () -> TopLevelDestination) {
    entry<BreedingRoute> { BreedingStartRoute(onOpen = backStack::navigate) }
    scannerEntries(
        back = { backStack.back() },
        // The scanner makes way for the screen the scan leads to, so back returns to the tab.
        open = { target ->
            backStack.back()
            when (target) {
                is ScanNavigation.Colony ->
                    backStack.navigate(ColonyDetailRoute(target.colonyId, printedNumber = target.printedNumber))
                is ScanNavigation.Hive ->
                    backStack.navigate(HiveDetailRoute(target.hiveId, fromScan = true, printedNumber = target.printedNumber))
                // QR-45: the batch in the container, or a new batch in a free one.
                is ScanNavigation.Batch -> backStack.navigate(BatchDetailRoute(target.batchId))
                is ScanNavigation.NewBatch -> backStack.navigate(BatchEditRoute(null, target.containerId))
            }
        },
    )
    mapEntries(
        back = { backStack.back() },
        openColonies = { backStack.navigate(ApiaryColoniesRoute(it, listOf(it))) },
        rememberNavigate = { rememberNavigate() },
    )
    hivesEntries(
        openMap = { backStack.navigate(ApiaryMapRoute) },
        chooseOnMap = { backStack.navigate(PickPositionRoute(it?.latitude, it?.longitude)) },
        navigate = backStack::navigate,
        back = { backStack.back() },
        printLabels = { backStack.navigate(LabelExportRoute(it)) },
        labelsInAdvance = { backStack.navigate(LabelExportRoute(null)) },
        scanHive = { backStack.navigate(ScanPickRoute) },
        selecting = SelectingActions(
            scan = { backStack.navigate(ScanSelectRoute(it)) },
            treat = { backStack.navigate(BatchTreatmentRoute(it)) },
            task = { backStack.navigate(BatchTaskRoute(it)) },
            template = { backStack.navigate(BatchTemplateRoute(it)) },
            scanWithTemplate = { backStack.navigate(ScanTemplateRoute(null)) },
            scanRemovals = { backStack.navigate(ScanRemovalRoute) },
            moveByScan = { backStack.navigate(ScanMoveRoute(it)) },
            addTask = { backStack.navigate(TaskEditRoute(null, TaskSubject.Apiary(it))) },
        ),
        colonySlots = ColonyDetailSlots(
            notices = { colonyId -> ColonyWithdrawalNotice(colonyId) },
            actions = { colonyId -> ColonyActions(colonyId, backStack::navigate) },
            tasks = { colonyId -> ColonyTasks(colonyId, onOpenTask = { backStack.navigate(TaskEditRoute(it)) }) },
            sections = { colonyId -> ColonySections(colonyId, backStack::navigate) },
        ),
        apiaryTasks = { apiaryId -> SubjectTasks(TaskSubject.Apiary(apiaryId), onOpenTask = { backStack.navigate(TaskEditRoute(it)) }) },
        historyRows = ColonyHistoryRows(
            inspection = { InspectionHistoryRow(it, onOpen = { id -> backStack.navigate(InspectionEditRoute(it.colonyId, id)) }) },
            treatment = { TreatmentHistoryRow(it, onOpen = { id -> backStack.navigate(TreatmentEditRoute(it.colonyId, id)) }) },
            harvest = { entry, batch -> HarvestHistoryRow(entry, batch) },
            removal = { HarvestRemovalHistoryRow(it, onOpen = { backStack.navigate(RemovalEditRoute(it.colonyId, it.meta.id)) }) },
            combChange = { CombChangeHistoryRow(it, onOpen = { id -> backStack.navigate(CombChangeEditRoute(it.colonyId, id)) }) },
            feeding = { FeedingHistoryRow(it, onOpen = { id -> backStack.navigate(FeedingEditRoute(it.colonyId, id)) }) },
        ),
        beesSwitch = { BeesSwitch(selected(), onSelect = backStack::select) },
        formColony = { backStack.navigate(ColonyFormationRoute(it)) },
        // RS-15: the hive of a mating nuc names its running series, so its QR label leads there.
        hiveFacts = { hiveId -> HiveRearingSeries(hiveId, onOpen = { backStack.navigate(RearingSeriesRoute(it)) }) },
        onApiaryShown = backStack::showApiary,
    )
    formationEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        openColony = { backStack.navigate(ColonyDetailRoute(it)) },
    )
    rearingEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        openColony = { backStack.navigate(ColonyDetailRoute(it)) },
        openQueen = { backStack.navigate(QueenRoute(it)) },
        openTask = { backStack.navigate(TaskEditRoute(it)) },
        openHive = { backStack.navigate(HiveDetailRoute(it)) },
    )
    queensEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        // QN-11: a colony the queen headed opens its detail.
        openColony = { backStack.navigate(ColonyDetailRoute(it)) },
        // KO-05: the Körung reports are taken with the camera of the app.
        takePhoto = { backStack.navigate(PhotoCaptureRoute(it)) },
        openSync = { backStack.navigate(SyncRoute) },
        // RS-19: the series a queen was made from.
        rearingSeries = { seriesId -> RearingSeriesLink(seriesId, onOpen = { backStack.navigate(RearingSeriesRoute(it)) }) },
    )
    inspectionsEntries(
        back = { backStack.back() },
        takePhoto = { backStack.navigate(PhotoCaptureRoute(it)) },
        openSync = { backStack.navigate(SyncRoute) },
        openFeeding = { colonyId, id -> backStack.navigate(FeedingEditRoute(colonyId, id)) },
    )
    labelsEntries(back = { backStack.back() })
}
