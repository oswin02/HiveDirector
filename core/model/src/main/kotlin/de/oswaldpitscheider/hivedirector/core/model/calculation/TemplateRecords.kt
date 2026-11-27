package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
import java.time.LocalDate
import java.util.UUID

/** TP-05: the form values of an ordinary record of today from a template; the record does not refer to it. */
object TemplateRecords {
    /** [personId] is this device's person (WA-02). Missing withdrawal days stay empty (TP-11, TP-22). */
    fun treatment(content: TemplateContent.Treatment, colonyId: UUID, today: LocalDate, personId: UUID?): TreatmentInput = TreatmentInput(
        colonyId = colonyId,
        date = today,
        endDate = content.lengthDays?.let { today.plusDays(it - 1L) },
        product = content.product,
        dose = content.dose,
        withdrawalDays = content.withdrawalDays,
        notes = content.notes,
        personId = personId,
    )

    /** The person in charge is the template's, not this device's. */
    fun task(content: TemplateContent.Task, colonyId: UUID, today: LocalDate): TaskInput = TaskInput(
        colonyId = colonyId,
        dueDate = today.plusDays(content.dueInDays.toLong()),
        title = content.title,
        notes = content.notes,
        personId = content.personId,
    )

    /** [personId] is this device's person (WA-02). The repository adds the hive of the colony (IN-06). */
    fun inspection(content: TemplateContent.Inspection, colonyId: UUID, today: LocalDate, personId: UUID?): InspectionInput = InspectionInput(
        colonyId = colonyId,
        date = today,
        strength = content.strength?.value,
        broodFrames = content.broodFrames,
        eggsSeen = content.eggsSeen,
        openBroodSeen = content.openBroodSeen,
        cappedBroodSeen = content.cappedBroodSeen,
        queenSeen = content.queenSeen,
        queenCells = content.queenCells,
        queenlessSuspected = content.queenlessSuspected,
        foodStores = content.foodStores?.value,
        notes = content.notes,
        personId = personId,
        gentleness = content.gentleness?.halves,
        calmness = content.calmness?.halves,
        swarmTendency = content.swarmTendency?.halves,
    )

    /** FD-13: [personId] is this device's person (WA-02). The repository adds the hive of the colony (FD-05). */
    fun feeding(content: TemplateContent.Feeding, colonyId: UUID, today: LocalDate, personId: UUID?): FeedingInput = FeedingInput(
        colonyId = colonyId,
        date = today,
        feed = content.feed,
        unit = content.unit,
        product = content.product,
        amountMilli = content.amountMilli,
        personId = personId,
        notes = content.notes,
    )
}
