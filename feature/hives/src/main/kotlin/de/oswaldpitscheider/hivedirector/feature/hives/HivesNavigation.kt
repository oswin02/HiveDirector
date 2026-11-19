package de.oswaldpitscheider.hivedirector.feature.hives

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.ApiaryContactRow
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.ApiaryEditScreen
import de.oswaldpitscheider.hivedirector.feature.hives.contact.ContactEditScreen
import de.oswaldpitscheider.hivedirector.feature.hives.contact.ContactScreen
import de.oswaldpitscheider.hivedirector.feature.hives.contact.ContactsScreen
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.SharedPositionScreen
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.ApiaryOverviewScreen
import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyDetailScreen
import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyEditScreen
import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyHistoryRows
import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyHistoryScreen
import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyListScreen
import de.oswaldpitscheider.hivedirector.feature.hives.colony.MoveColonyScreen
import de.oswaldpitscheider.hivedirector.feature.hives.colony.SelectingActions
import de.oswaldpitscheider.hivedirector.feature.hives.hive.HiveDetailScreen
import de.oswaldpitscheider.hivedirector.feature.hives.hive.HiveEditScreen
import de.oswaldpitscheider.hivedirector.feature.hives.hive.HiveListScreen
import de.oswaldpitscheider.hivedirector.feature.hives.hive.PutInColonyScreen
import de.oswaldpitscheider.hivedirector.feature.hives.hive.ScanHint
import de.oswaldpitscheider.hivedirector.feature.hives.migrate.MigrateScreen
import de.oswaldpitscheider.hivedirector.feature.hives.migrate.MigrateSource
import java.util.UUID

/** Start of the area "Apiaries" (LO-05, LO-15, ADR 0054): the apiary overview, whatever the number of apiaries. */
data object ApiariesRoute : NavKey

/** Start of the area "Colonies" (LO-05, LO-14): all colonies, grouped by apiary. */
data object ColonyListRoute : NavKey

/** The colonies of one apiary (LO-04); editing the apiary is reached from there. */
data class ApiaryColoniesRoute(val apiaryId: UUID) : NavKey

/**
 * Colony detail. [fromScan] opens it from a scan (IN-08); [printedNumber] is the number on the scanned label when
 * it differs from the hive's (QR-23).
 */
data class ColonyDetailRoute(val id: UUID, val fromScan: Boolean = false, val printedNumber: String? = null) : NavKey

/** HM-42: all records of a colony, grouped by year. */
data class ColonyHistoryRoute(val colonyId: UUID) : NavKey

/** Moves a colony, or places one without a hive. */
data class MoveColonyRoute(val id: UUID) : NavKey

/** Colony edit; a null [id] creates a new colony, in [hiveId] when given (HM-39). */
data class ColonyEditRoute(val id: UUID?, val hiveId: UUID? = null) : NavKey

/** All hives, reached from the apiary overview or the colony list. */
data object HiveListRoute : NavKey

/** Hive detail; [fromScan] and [printedNumber] as for [ColonyDetailRoute] (IN-09, QR-23). */
data class HiveDetailRoute(val id: UUID, val fromScan: Boolean = false, val printedNumber: String? = null) : NavKey

/** HM-39: puts an existing colony without a hive into the empty hive [hiveId]. */
data class PutInColonyRoute(val hiveId: UUID) : NavKey

/** Hive edit; a null [id] creates a new hive. */
data class HiveEditRoute(val id: UUID?) : NavKey

/** WA-12, WA-13: moves hives with their colonies to another apiary. */
data class MigrateRoute(val source: MigrateSource, val target: UUID? = null) : NavKey

/**
 * AL-05: the apiary that gets a position [latitude] and [longitude] shared from a map app, a new one or an existing one.
 * The choice leads to [ApiaryEditRoute].
 */
data class SharedPositionRoute(val latitude: Double, val longitude: Double) : NavKey

/** Apiary edit; a null [id] creates a new apiary; with [latitude] and [longitude] the coordinates are filled in (AL-05). */
data class ApiaryEditRoute(val id: UUID?, val latitude: Double? = null, val longitude: Double? = null) : NavKey

/** AC-02, AC-17: the contacts of the apiaries, reached from the apiary overview. */
data object ContactsRoute : NavKey

/** AC-03: the page of a contact. */
data class ContactRoute(val id: UUID) : NavKey

/** AC-01: contact edit; a null [id] creates a new contact. */
data class ContactEditRoute(val id: UUID?) : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [colonyNotices] and
 * [colonySections] show the parts of a colony's detail that belong to other features: notices at the top,
 * sections such as inspections and treatments below the facts; [apiaryTasks] the open tasks of an apiary (WA-21). [scanHive] opens the scanner for a hive picker,
 * which hands the hive back through `PickedHive` (HM-40).
 */
fun EntryProviderScope<NavKey>.hivesEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    printLabels: (hiveIds: List<UUID>) -> Unit,
    labelsInAdvance: () -> Unit,
    scanHive: () -> Unit,
    selecting: SelectingActions,
    colonyNotices: @Composable (colonyId: UUID, fromScan: Boolean) -> Unit,
    colonySections: @Composable (colonyId: UUID) -> Unit,
    apiaryTasks: @Composable (apiaryId: UUID) -> Unit,
    historyRows: ColonyHistoryRows,
    /** QN-01: the list of queens, from another feature. */
    queens: () -> Unit,
    /** CF-02: the form of a colony formation, from another feature. */
    formation: () -> Unit,
    /** CF-12: the list of the formed colonies, from another feature. */
    formed: () -> Unit,
    /** CF-02: the same form with this colony as the mother colony. */
    formColony: (UUID) -> Unit,
) {
    entry<ApiariesRoute> { ApiaryOverview(navigate, onBack = null) }
    entry<ColonyListRoute> {
        ColonyListScreen(
            onAdd = { navigate(ColonyEditRoute(null)) },
            onOpen = { navigate(ColonyDetailRoute(it)) },
            selecting = selecting,
            onMigrate = { navigate(MigrateRoute(it)) },
            onQueens = queens,
            onFormation = formation,
            onFormed = formed,
        )
    }
    entry<ApiaryColoniesRoute> { route ->
        ColonyListScreen(
            onAdd = { navigate(ColonyEditRoute(null)) },
            onOpen = { navigate(ColonyDetailRoute(it)) },
            selecting = selecting,
            onMigrate = { navigate(MigrateRoute(it)) },
            onQueens = queens,
            onFormation = formation,
            onFormed = formed,
            apiaryId = route.apiaryId,
            onBack = back,
            onEditApiary = { navigate(ApiaryEditRoute(route.apiaryId)) },
            apiaryTasks = { apiaryTasks(route.apiaryId) },
            apiaryContact = { ApiaryContactRow(route.apiaryId, onOpenContact = { navigate(ContactRoute(it)) }) },
        )
    }
    entry<ContactsRoute> {
        ContactsScreen(onAdd = { navigate(ContactEditRoute(null)) }, onOpen = { navigate(ContactRoute(it)) }, onBack = back)
    }
    entry<ContactRoute> { route ->
        ContactScreen(
            id = route.id,
            onEdit = { navigate(ContactEditRoute(route.id)) },
            onOpenApiary = { navigate(ApiaryColoniesRoute(it)) },
            onClose = back,
        )
    }
    entry<ContactEditRoute> { route -> ContactEditScreen(id = route.id, onClose = back) }
    entry<ColonyDetailRoute> { route ->
        ColonyDetailScreen(
            id = route.id,
            notices = {
                route.printedNumber?.let { ScanHint(stringResource(R.string.hives_scan_number_differs, it)) }
                colonyNotices(route.id, route.fromScan)
            },
            sections = { colonySections(route.id) },
            onOpenHive = { navigate(HiveDetailRoute(it)) },
            onMove = { navigate(MoveColonyRoute(route.id)) },
            onEdit = { navigate(ColonyEditRoute(route.id)) },
            onShowHistory = { navigate(ColonyHistoryRoute(route.id)) },
            onFormColony = { formColony(route.id) },
            onClose = back,
        )
    }
    entry<ColonyHistoryRoute> { route -> ColonyHistoryScreen(route.colonyId, historyRows, onClose = back) }
    entry<MoveColonyRoute> { route -> MoveColonyScreen(id = route.id, onClose = back, onScanHive = scanHive) }
    entry<ColonyEditRoute> { route ->
        ColonyEditScreen(
            id = route.id,
            hiveId = route.hiveId,
            onScanHive = scanHive,
            // A new colony opens its detail in place of the form, so back returns to the list.
            onCreated = { created ->
                back()
                navigate(ColonyDetailRoute(created))
            },
            onClose = back,
        )
    }
    entry<HiveListRoute> {
        HiveListScreen(
            onAdd = { navigate(HiveEditRoute(null)) },
            onOpen = { navigate(HiveDetailRoute(it)) },
            onPrintLabels = printLabels,
            onLabelsInAdvance = labelsInAdvance,
            onBack = back,
        )
    }
    entry<HiveDetailRoute> { route ->
        HiveDetailScreen(
            id = route.id,
            fromScan = route.fromScan,
            printedNumber = route.printedNumber,
            onOpenColony = { navigate(ColonyDetailRoute(it)) },
            onEdit = { navigate(HiveEditRoute(route.id)) },
            onMigrate = { navigate(MigrateRoute(MigrateSource.Hives(listOf(route.id)))) },
            onNewColony = { navigate(ColonyEditRoute(null, hiveId = route.id)) },
            onPutInExisting = { navigate(PutInColonyRoute(route.id)) },
            onClose = back,
        )
    }
    entry<PutInColonyRoute> { route -> PutInColonyScreen(route.hiveId, onClose = back) }
    entry<MigrateRoute> { route -> MigrateScreen(route.source, route.target, onClose = back) }
    entry<HiveEditRoute> { route ->
        HiveEditScreen(
            id = route.id,
            // A new hive opens its detail in place of the form, so back returns to the list.
            onCreated = { created ->
                back()
                navigate(HiveDetailRoute(created))
            },
            onClose = back,
        )
    }
    entry<SharedPositionRoute> { route ->
        SharedPositionScreen(
            onChoose = { id ->
                // The chooser makes way for the edit, so back returns to where the share came from.
                back()
                navigate(ApiaryEditRoute(id, route.latitude, route.longitude))
            },
            onClose = back,
        )
    }
    entry<ApiaryEditRoute> { route -> ApiaryEditScreen(id = route.id, latitude = route.latitude, longitude = route.longitude, onClose = back) }
}

@Composable
private fun ApiaryOverview(navigate: (NavKey) -> Unit, onBack: (() -> Unit)?) {
    ApiaryOverviewScreen(
        onAdd = { navigate(ApiaryEditRoute(null)) },
        onOpen = { navigate(ApiaryColoniesRoute(it)) },
        onContacts = { navigate(ContactsRoute) },
        onBack = onBack,
    )
}
