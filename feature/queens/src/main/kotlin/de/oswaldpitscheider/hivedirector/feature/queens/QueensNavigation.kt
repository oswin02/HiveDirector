package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.util.UUID

/** The queens of the operation (QN-01 to QN-03), reached from the colony list. */
data object QueensRoute : NavKey

/** A queen with her pedigree and her colonies (QN-08, QN-11). */
data class QueenRoute(val id: UUID) : NavKey

/** A queen; a null [id] adds a new one, from [colonyId] heading that colony (QN-10). */
data class QueenEditRoute(val id: UUID?, val colonyId: UUID? = null) : NavKey

/** A queen comes to a colony: from the colony ([colonyId]) or from her page ([queenId]) (QN-10, QN-12, QN-13). */
data class QueenAssignRoute(val colonyId: UUID? = null, val queenId: UUID? = null) : NavKey

/** BT-09: a needle test; a null [id] records a new one of [colonyId]. */
data class NeedleTestEditRoute(val id: UUID?, val colonyId: UUID? = null) : NavKey

/** BT-10: a powdered sugar test; a null [id] records a new one of [colonyId]. */
data class SugarTestEditRoute(val id: UUID?, val colonyId: UUID? = null) : NavKey

/** BT-06: a yearly breeding assessment; a null [id] adds a new one of [colonyId]. */
data class AssessmentEditRoute(
    val id: UUID?,
    val colonyId: UUID? = null,
    val step: AssessmentStep = AssessmentStep.ALL,
    val year: Int? = null,
) : NavKey

/** KO-01: a Körung result; a null [id] records a new one of [queenId]. */
data class KoerungEditRoute(val id: UUID?, val queenId: UUID? = null) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.queensEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    /** QN-11: opens a colony the queen headed, in the hives feature. */
    openColony: (UUID) -> Unit,
    /** KO-05: opens the camera of the app for [remaining] more papers (the scanner feature). */
    takePhoto: (remaining: Int) -> Unit,
    openSync: () -> Unit,
    /** RS-19: names the rearing series a queen was made from and opens it (the rearing feature). */
    rearingSeries: @Composable (UUID) -> Unit,
) {
    entry<QueensRoute> { QueensScreen(onBack = back, onAdd = { navigate(QueenEditRoute(null)) }, onOpen = { navigate(QueenRoute(it)) }) }
    entry<QueenRoute> { route ->
        QueenScreen(
            id = route.id,
            onClose = back,
            onEdit = { navigate(QueenEditRoute(route.id)) },
            onAssign = { navigate(QueenAssignRoute(queenId = route.id)) },
            onOpenQueen = { navigate(QueenRoute(it)) },
            onOpenColony = openColony,
            onAddKoerung = { navigate(KoerungEditRoute(null, route.id)) },
            onOpenKoerung = { navigate(KoerungEditRoute(it)) },
            rearingSeries = rearingSeries,
        )
    }
    entry<QueenEditRoute> { route -> QueenEditScreen(id = route.id, colonyId = route.colonyId, onClose = back) }
    entry<NeedleTestEditRoute> { route -> NeedleTestEditScreen(id = route.id, colonyId = route.colonyId, onClose = back) }
    entry<SugarTestEditRoute> { route -> SugarTestEditScreen(id = route.id, colonyId = route.colonyId, onClose = back) }
    entry<KoerungEditRoute> { route -> KoerungEditScreen(id = route.id, queenId = route.queenId, onClose = back, onTakePhoto = takePhoto, onOpenSync = openSync) }
    entry<AssessmentEditRoute> { route -> AssessmentEditScreen(id = route.id, colonyId = route.colonyId, step = route.step, year = route.year, onClose = back) }
    entry<QueenAssignRoute> { route -> QueenAssignScreen(colonyId = route.colonyId, queenId = route.queenId, onClose = back) }
}
