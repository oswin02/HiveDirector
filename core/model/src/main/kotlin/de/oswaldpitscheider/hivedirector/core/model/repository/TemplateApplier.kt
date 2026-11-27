package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Template
import java.time.LocalDate
import java.util.UUID

/** The record made from a template, so it can be taken back (TP-11, TP-23). */
sealed interface SavedRecord {
    val id: UUID

    data class Treatment(override val id: UUID) : SavedRecord

    data class Task(override val id: UUID) : SavedRecord

    data class Inspection(override val id: UUID) : SavedRecord

    /** FD-13 */
    data class Feeding(override val id: UUID) : SavedRecord
}

/** One record made from a template for [colonyId]; [version] is the one it was saved with. */
data class AppliedRecord(val colonyId: UUID, val record: SavedRecord, val version: Int)

sealed interface ApplyResult {
    /** TP-22: a treatment template without withdrawal days needs them first; nothing was saved. */
    data object NeedsWithdrawalDays : ApplyResult

    /** [saved] in the order of the colonies; [notSaved] are colonies that could not get a record, e.g. deleted meanwhile. */
    data class Done(val saved: List<AppliedRecord>, val notSaved: List<UUID>) : ApplyResult
}

/** TP-23: what "Undo all" did. */
data class UndoResult(
    /** Records deleted again. */
    val removed: List<AppliedRecord>,
    /** Records changed since they were made; they are kept. */
    val kept: List<AppliedRecord>,
)

/** Makes ordinary records from a [Template] for several colonies at once (TP-05, TP-20, TP-21). */
interface TemplateApplier {
    /**
     * One record of [template] for each of [colonyIds], in one transaction (TP-20). The record is the ordinary record of
     * [today] by [personId] (TP-05); a treatment template without withdrawal days uses [withdrawalDays] (TP-22). A treatment
     * names the purchase of its medicine, [purchaseId], when one is given (TR-09); tasks and inspections have none.
     */
    suspend fun apply(
        template: Template,
        colonyIds: List<UUID>,
        today: LocalDate,
        personId: UUID?,
        withdrawalDays: Int? = null,
        purchaseId: UUID? = null,
    ): ApplyResult

    /** Deletes the [records] that are unchanged since they were made and reports the changed ones as kept (TP-23). */
    suspend fun undo(records: List<AppliedRecord>): UndoResult
}
