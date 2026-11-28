package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyDetailSlots
import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.feature.about.AboutRoute
import de.oswaldpitscheider.hivedirector.feature.about.aboutEntries
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchDetailRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchEditRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchListRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.RemovalEditRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.ColonyHarvest
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.RecordRemovalButton
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.HarvestHistoryRow
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.HarvestRemovalHistoryRow
import de.oswaldpitscheider.hivedirector.feature.harvest.harvestEntries
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyDetailRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyHistoryRoute
import de.oswaldpitscheider.hivedirector.feature.hives.HiveDetailRoute
import de.oswaldpitscheider.hivedirector.feature.hives.HiveListRoute
import de.oswaldpitscheider.hivedirector.feature.hives.MigrateRoute
import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyHistoryRows
import de.oswaldpitscheider.hivedirector.feature.hives.colony.SelectingActions
import de.oswaldpitscheider.hivedirector.feature.map.ApiaryMapRoute
import de.oswaldpitscheider.hivedirector.feature.map.PickPositionRoute
import de.oswaldpitscheider.hivedirector.feature.map.StationMapRoute
import de.oswaldpitscheider.hivedirector.feature.map.mapEntries
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.rememberNavigate
import de.oswaldpitscheider.hivedirector.feature.hives.ApiaryColoniesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.hivesEntries
import de.oswaldpitscheider.hivedirector.feature.hives.migrate.MigrateSource
import de.oswaldpitscheider.hivedirector.feature.inspections.CombChangeEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.FeedingEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.FeedingsRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.InspectionEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.combs.ColonyBoxes
import de.oswaldpitscheider.hivedirector.feature.inspections.combs.CombChangeHistoryRow
import de.oswaldpitscheider.hivedirector.feature.inspections.feeding.ColonyFeedings
import de.oswaldpitscheider.hivedirector.feature.inspections.feeding.FeedingHistoryRow
import de.oswaldpitscheider.hivedirector.feature.inspections.edit.InspectionTemplateFields
import de.oswaldpitscheider.hivedirector.feature.inspections.history.ColonyNextInspection
import de.oswaldpitscheider.hivedirector.feature.inspections.history.ColonyTraits
import de.oswaldpitscheider.hivedirector.feature.inspections.history.InspectionHistoryRow
import de.oswaldpitscheider.hivedirector.feature.inspections.inspectionsEntries
import de.oswaldpitscheider.hivedirector.feature.labels.ContainerLabelsRoute
import de.oswaldpitscheider.hivedirector.feature.labels.LabelExportRoute
import de.oswaldpitscheider.hivedirector.feature.labels.labelsEntries
import de.oswaldpitscheider.hivedirector.feature.reminders.BatchTaskRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.BatchTreatmentRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.TaskEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.subject.SubjectTasks
import de.oswaldpitscheider.hivedirector.feature.reminders.TreatmentEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.ColonyTasks
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.ColonyWithdrawalNotice
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.TreatmentHistoryRow
import de.oswaldpitscheider.hivedirector.feature.reminders.permission.NotificationPermissionStatus
import de.oswaldpitscheider.hivedirector.feature.calendar.calendarEntries
import de.oswaldpitscheider.hivedirector.feature.reminders.remindersEntries
import de.oswaldpitscheider.hivedirector.feature.register.RegisterRoute
import de.oswaldpitscheider.hivedirector.feature.register.registerEntries
import de.oswaldpitscheider.hivedirector.feature.scanner.PhotoCaptureRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanContainerPickRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanMoveRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanNavigation
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanPickRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanRemovalRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanSelectRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanTemplateRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.scannerEntries
import de.oswaldpitscheider.hivedirector.feature.settings.PeopleRoute
import de.oswaldpitscheider.hivedirector.feature.settings.SettingsRoute
import de.oswaldpitscheider.hivedirector.feature.settings.settingsEntries
import de.oswaldpitscheider.hivedirector.feature.sync.SyncRoute
import de.oswaldpitscheider.hivedirector.feature.sync.syncEntries
import de.oswaldpitscheider.hivedirector.feature.sync.unreadSyncNotices
import de.oswaldpitscheider.hivedirector.feature.weather.WeatherRoute
import de.oswaldpitscheider.hivedirector.feature.weather.weatherEntries
import de.oswaldpitscheider.hivedirector.feature.harvest.FillingEditRoute
import de.oswaldpitscheider.hivedirector.feature.logbook.logbookEntries
import de.oswaldpitscheider.hivedirector.feature.stock.FillingItemChoice
import de.oswaldpitscheider.hivedirector.feature.money.moneyEntries
import de.oswaldpitscheider.hivedirector.feature.sales.SaleEditRoute
import de.oswaldpitscheider.hivedirector.feature.evaluations.evaluationsEntries
import de.oswaldpitscheider.hivedirector.feature.sales.BatchSalesRoute
import de.oswaldpitscheider.hivedirector.feature.sales.BatchStockLink
import de.oswaldpitscheider.hivedirector.feature.sales.salesEntries
import de.oswaldpitscheider.hivedirector.feature.stock.stockEntries
import de.oswaldpitscheider.hivedirector.feature.formation.ColonyFormationRoute
import de.oswaldpitscheider.hivedirector.feature.formation.ColonyFormationSection
import de.oswaldpitscheider.hivedirector.feature.formation.FormationRoute
import de.oswaldpitscheider.hivedirector.feature.formation.formationEntries
import de.oswaldpitscheider.hivedirector.feature.queens.AssessmentEditRoute
import de.oswaldpitscheider.hivedirector.feature.queens.AssessmentStep
import de.oswaldpitscheider.hivedirector.feature.queens.ColonyAssessment
import de.oswaldpitscheider.hivedirector.feature.queens.ColonyQueen
import de.oswaldpitscheider.hivedirector.feature.queens.ColonyVarroa
import de.oswaldpitscheider.hivedirector.feature.queens.ColonyYield
import de.oswaldpitscheider.hivedirector.feature.queens.NeedleTestEditRoute
import de.oswaldpitscheider.hivedirector.feature.queens.SugarTestEditRoute
import de.oswaldpitscheider.hivedirector.feature.queens.QueenAssignRoute
import de.oswaldpitscheider.hivedirector.feature.queens.QueenEditRoute
import de.oswaldpitscheider.hivedirector.feature.queens.QueenRoute
import de.oswaldpitscheider.hivedirector.feature.queens.queensEntries
import de.oswaldpitscheider.hivedirector.feature.time.timeEntries
import de.oswaldpitscheider.hivedirector.feature.about.rememberOpenManual
import de.oswaldpitscheider.hivedirector.feature.templates.BatchTemplateRoute
import de.oswaldpitscheider.hivedirector.feature.templates.TemplatesRoute
import de.oswaldpitscheider.hivedirector.feature.templates.quick.ColonyQuickActions
import de.oswaldpitscheider.hivedirector.feature.templates.templatesEntries
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR

/** Bottom bar or navigation rail (LS-01), scan button (LS-02) and the screen on top of the back stack. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiveDirectorApp(
    backStack: AppBackStack,
    onExit: () -> Unit,
    /** BU-02: the extended view shows the area Business in the bar. */
    extendedView: Boolean = true,
    noPositionShared: Boolean = false,
    onDismissNoPositionShared: () -> Unit = {},
    resolvingShared: Boolean = false,
    onCancelLookup: () -> Unit = {},
) {
    val state by backStack.state.collectAsState()
    val unreadSyncNotices = unreadSyncNotices()
    val openManual = rememberOpenManual()

    // NavDisplay handles back only while the tab has more than one screen.
    BackHandler(enabled = state.entries.size == 1) {
        if (!backStack.back()) onExit()
    }

    // LS-01: the bottom bar in a compact window, as before; a navigation rail from medium width (ADR 0031).
    val rail = currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    // LF-10: the bottom bar makes way for the open keyboard, so the screen above it keeps the space.
    val type = when {
        rail -> NavigationSuiteType.NavigationRail
        WindowInsets.isImeVisible -> NavigationSuiteType.None
        else -> NavigationSuiteType.NavigationBar
    }
    NavigationSuiteScaffold(
        navigationSuiteType = type,
        navigationItems = {
            NavArea.shown(extendedView).forEach { area ->
                NavigationSuiteItem(
                    selected = area == state.area,
                    onClick = { backStack.selectArea(area) },
                    icon = { Icon(painterResource(area.icon), contentDescription = null) },
                    label = { Text(stringResource(area.label)) },
                    navigationSuiteType = type,
                    badge = if (area == NavArea.MORE && unreadSyncNotices) ({ Badge() }) else null,
                )
            }
        },
        // LS-02: the scan button on the start screens, the colony list of an apiary and the colony and hive detail, floating above the bar or at the top of the rail.
        primaryActionContent = {
            if (state.showsScanButton) {
                FloatingActionButton(onClick = { backStack.navigate(state.scanRoute) }) {
                    Icon(painterResource(UiR.drawable.ic_qr_code_scanner), stringResource(R.string.scan_hive))
                }
            }
        },
    ) {
        NavDisplay(
            backStack = state.entries,
            onBack = { backStack.back() },
            // Each screen keeps its own saved state and ViewModels while it is on the back stack.
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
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
                entry<BreedingRoute> { BreedingStartRoute(onOpen = backStack::navigate) }
                entry<BusinessRoute> { BusinessStartRoute(onOpen = backStack::navigate) }
                entry<MoreRoute> {
                    MoreScreen(
                        onHives = { backStack.navigate(HiveListRoute) },
                        onHarvest = { backStack.navigate(BatchListRoute) },
                        onRegister = { backStack.navigate(RegisterRoute) },
                        onTemplates = { backStack.navigate(TemplatesRoute) },
                        onSync = { backStack.navigate(SyncRoute) },
                        onPeople = { backStack.navigate(PeopleRoute) },
                        onSettings = { backStack.navigate(SettingsRoute) },
                        onWeather = { backStack.navigate(WeatherRoute) },
                        onManual = openManual,
                        onAbout = { backStack.navigate(AboutRoute) },
                        unreadSyncNotices = unreadSyncNotices,
                    )
                }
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
                    beesSwitch = { BeesSwitch(state.selected, onSelect = backStack::select) },
                    formColony = { backStack.navigate(ColonyFormationRoute(it)) },
                    onApiaryShown = backStack::showApiary,
                )
                formationEntries(
                    navigate = backStack::navigate,
                    back = { backStack.back() },
                    openColony = { backStack.navigate(ColonyDetailRoute(it)) },
                )
                queensEntries(
                    navigate = backStack::navigate,
                    back = { backStack.back() },
                    // QN-11: a colony the queen headed opens its detail.
                    openColony = { backStack.navigate(ColonyDetailRoute(it)) },
                    // KO-05: the Körung reports are taken with the camera of the app.
                    takePhoto = { backStack.navigate(PhotoCaptureRoute(it)) },
                    openSync = { backStack.navigate(SyncRoute) },
                )
                inspectionsEntries(
                    back = { backStack.back() },
                    takePhoto = { backStack.navigate(PhotoCaptureRoute(it)) },
                    openSync = { backStack.navigate(SyncRoute) },
                    openFeeding = { colonyId, id -> backStack.navigate(FeedingEditRoute(colonyId, id)) },
                )
                remindersEntries(
                    navigate = backStack::navigate,
                    back = { backStack.back() },
                    openColony = { backStack.navigate(ColonyDetailRoute(it)) },
                    // RM-40: an open out-wintering opens the breeding assessment of its colony and year.
                    openAssessment = { colonyId, assessmentId -> backStack.navigate(AssessmentEditRoute(assessmentId, colonyId, AssessmentStep.OUT)) },
                    dueSwitch = { DueViewSwitch(state.selected, onSelect = backStack::select) },
                )
                calendarEntries(
                    navigate = backStack::navigate,
                    back = { backStack.back() },
                    dueSwitch = { DueViewSwitch(state.selected, onSelect = backStack::select) },
                    openColony = { backStack.navigate(ColonyDetailRoute(it)) },
                    // CA-13: a withdrawal end opens its treatment.
                    openTreatment = { colonyId, treatmentId -> backStack.navigate(TreatmentEditRoute(colonyId, treatmentId)) },
                    openAssessment = { colonyId, assessmentId -> backStack.navigate(AssessmentEditRoute(assessmentId, colonyId, AssessmentStep.OUT)) },
                    openTask = { backStack.navigate(TaskEditRoute(it)) },
                )
                settingsEntries(back = { backStack.back() }, navigate = { backStack.navigate(it) }, permissions = { NotificationPermissionStatus() })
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
                labelsEntries(back = { backStack.back() })
                templatesEntries(
                    navigate = backStack::navigate,
                    back = { backStack.back() },
                    inspectionFields = { values, onChange -> InspectionTemplateFields(values, onChange) },
                    scanWithTemplate = { backStack.navigate(ScanTemplateRoute(null)) },
                )
                registerEntries(
                    navigate = backStack::navigate,
                    back = { backStack.back() },
                    openTreatment = { backStack.navigate(TreatmentEditRoute(it.colonyId, it.meta.id)) },
                    takePhoto = { backStack.navigate(PhotoCaptureRoute(it)) },
                    openSync = { backStack.navigate(SyncRoute) },
                )
                syncEntries(back = { backStack.back() })
                aboutEntries(back = { backStack.back() })
                weatherEntries(
                    navigate = backStack::navigate,
                    back = { backStack.back() },
                    openStationMap = { backStack.navigate(StationMapRoute) },
                )
            },
        )
    }
    // AL-05: a shared Google Maps short link is being looked up.
    if (resolvingShared) {
        AlertDialog(
            onDismissRequest = onCancelLookup,
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(16.dp))
                    Text(stringResource(R.string.shared_resolving))
                }
            },
            confirmButton = { TextButton(onClick = onCancelLookup) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
    // AL-05: a shared place without a position says how to copy the coordinates.
    if (noPositionShared) {
        NoticeDialog(
            title = stringResource(R.string.shared_no_position_title),
            text = stringResource(R.string.shared_no_position_text),
            onDismiss = onDismissNoPositionShared,
        )
    }
}

/** The top of the colony detail: an active withdrawal period, and after a scan the inspection in one tap (IN-08). */
/** HM-44: three buttons share a row, so their text gets the room the default padding would take. */
private val ColonyActionPadding = PaddingValues(horizontal = 8.dp)

/**
 * HM-44 (ADR 0081): the frequent actions of the colony detail below its header: "Record inspection", then combs and boxes
 * and treatment, feeding and task, and removal, the next inspection due and the quick actions (TP-10, TP-11).
 */
@Composable
private fun ColonyActions(colonyId: UUID, navigate: (NavKey) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        Button(onClick = { navigate(InspectionEditRoute(colonyId, null)) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(InspectionsR.string.inspections_add))
        }
        // CB-01: combs and boxes next to the treatment, task and removal below them.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { navigate(CombChangeEditRoute(colonyId, null)) }, modifier = Modifier.weight(1f), contentPadding = ColonyActionPadding) {
                Text(stringResource(InspectionsR.string.inspections_combs_action), maxLines = 1)
            }
            OutlinedButton(onClick = { navigate(TreatmentEditRoute(colonyId, null)) }, modifier = Modifier.weight(1f), contentPadding = ColonyActionPadding) {
                Text(stringResource(RemindersR.string.reminders_colony_action_treatment), maxLines = 1)
            }
        }
        // FD-03: feeding next to the task.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { navigate(FeedingEditRoute(colonyId, null)) }, modifier = Modifier.weight(1f), contentPadding = ColonyActionPadding) {
                Text(stringResource(InspectionsR.string.inspections_feeding_action), maxLines = 1)
            }
            OutlinedButton(onClick = { navigate(TaskEditRoute(null, TaskSubject.Colony(colonyId))) }, modifier = Modifier.weight(1f), contentPadding = ColonyActionPadding) {
                Text(stringResource(RemindersR.string.reminders_colony_action_task), maxLines = 1)
            }
        }
        // HV-18: only when the hive type allows removals.
        RecordRemovalButton(colonyId, onRecord = { navigate(RemovalEditRoute(colonyId, null)) }, modifier = Modifier.fillMaxWidth(), contentPadding = ColonyActionPadding)
        // CB-07: the honey supers and drone frames in the colony.
        ColonyBoxes(colonyId)
        // FD-10: what the colony was fed this year.
        ColonyFeedings(colonyId, onOpen = { navigate(FeedingsRoute(colonyId)) })
        ColonyNextInspection(colonyId)
        ColonyQuickActions(colonyId, onOpenTreatmentForm = { navigate(TreatmentEditRoute(colonyId, null, it)) })
    }
}

/**
 * The rarer parts of the colony detail that belong to other features (architecture: slots filled by `:app`), below
 * its facts in the order of HM-41 (ADR 0081): harvest, queen, Varroa tests, assessment, yield, traits of the year and
 * colony formation. "Show all" opens the colony history.
 */
@Composable
private fun ColonySections(colonyId: UUID, navigate: (NavKey) -> Unit) {
    val showAll = { navigate(ColonyHistoryRoute(colonyId)) }
    Column {
        ColonyHarvest(
            colonyId = colonyId,
            onOpenRemoval = { navigate(RemovalEditRoute(colonyId, it)) },
            onOpenBatch = { navigate(BatchDetailRoute(it)) },
            onShowAll = showAll,
        )
        // QN-11: the current queen and the earlier ones.
        ColonyQueen(
            colonyId = colonyId,
            onOpenQueen = { navigate(QueenRoute(it)) },
            onAddQueen = { navigate(QueenEditRoute(null, colonyId)) },
            onChangeQueen = { navigate(QueenAssignRoute(colonyId = colonyId)) },
        )
        // BT-09 to BT-12: the Varroa tests and the exclusion from breeding.
        ColonyVarroa(
            colonyId = colonyId,
            onAddNeedleTest = { navigate(NeedleTestEditRoute(null, colonyId)) },
            onAddSugarTest = { navigate(SugarTestEditRoute(null, colonyId)) },
            onOpenNeedleTest = { navigate(NeedleTestEditRoute(it)) },
            onOpenSugarTest = { navigate(SugarTestEditRoute(it)) },
        )
        // BT-06, BT-07: the yearly assessment and the winter hardiness; BT-08: the yield of the last years.
        ColonyAssessment(
            colonyId = colonyId,
            onAdd = { step, year -> navigate(AssessmentEditRoute(null, colonyId, step, year)) },
            onOpen = { navigate(AssessmentEditRoute(it)) },
        )
        ColonyYield(colonyId = colonyId)
        // BT-04, BT-05: the traits of the year.
        ColonyTraits(colonyId)
        // CF-10: how the colony was formed and the colonies formed from it.
        ColonyFormationSection(
            colonyId = colonyId,
            onOpenColony = { navigate(ColonyDetailRoute(it)) },
            onOpenFormation = { navigate(FormationRoute(it)) },
        )
    }
}

