package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchDetailRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.RemovalEditRoute
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.ColonyHarvest
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.RecordRemovalButton
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyDetailRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyHistoryRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.CombChangeEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.FeedingEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.FeedingsRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.InspectionEditRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.combs.ColonyBoxes
import de.oswaldpitscheider.hivedirector.feature.inspections.feeding.ColonyFeedings
import de.oswaldpitscheider.hivedirector.feature.inspections.history.ColonyNextInspection
import de.oswaldpitscheider.hivedirector.feature.inspections.history.ColonyTraits
import de.oswaldpitscheider.hivedirector.feature.reminders.TaskEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.TreatmentEditRoute
import de.oswaldpitscheider.hivedirector.feature.formation.ColonyFormationSection
import de.oswaldpitscheider.hivedirector.feature.formation.FormationRoute
import de.oswaldpitscheider.hivedirector.feature.queens.AssessmentEditRoute
import de.oswaldpitscheider.hivedirector.feature.queens.ColonyAssessment
import de.oswaldpitscheider.hivedirector.feature.queens.ColonyQueen
import de.oswaldpitscheider.hivedirector.feature.rearing.ColonyRearingSeries
import de.oswaldpitscheider.hivedirector.feature.rearing.RearingSeriesRoute
import de.oswaldpitscheider.hivedirector.feature.queens.ColonyVarroa
import de.oswaldpitscheider.hivedirector.feature.queens.ColonyYield
import de.oswaldpitscheider.hivedirector.feature.queens.NeedleTestEditRoute
import de.oswaldpitscheider.hivedirector.feature.queens.SugarTestEditRoute
import de.oswaldpitscheider.hivedirector.feature.queens.QueenAssignRoute
import de.oswaldpitscheider.hivedirector.feature.queens.QueenEditRoute
import de.oswaldpitscheider.hivedirector.feature.queens.QueenRoute
import de.oswaldpitscheider.hivedirector.feature.templates.quick.ColonyQuickActions
import java.util.UUID
import de.oswaldpitscheider.hivedirector.feature.inspections.R as InspectionsR
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR

/** HM-44: three buttons share a row, so their text gets the room the default padding would take. */
private val ColonyActionPadding = PaddingValues(horizontal = 8.dp)

/**
 * HM-44 (ADR 0081): the frequent actions of the colony detail below its header: "Record inspection", then combs and boxes
 * and treatment, feeding and task, and removal, the next inspection due and the quick actions (TP-10, TP-11).
 */
@Composable
internal fun ColonyActions(colonyId: UUID, navigate: (NavKey) -> Unit) {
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
 * colony formation with the rearing series of its queen cell. "Show all" opens the colony history.
 */
@Composable
internal fun ColonySections(colonyId: UUID, navigate: (NavKey) -> Unit) {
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
        // RS-32, RS-20: the rearing series of the queen cell, with "Create queen".
        ExtendedOnly { ColonyRearingSeries(colonyId, onOpen = { navigate(RearingSeriesRoute(it)) }) }
    }
}
