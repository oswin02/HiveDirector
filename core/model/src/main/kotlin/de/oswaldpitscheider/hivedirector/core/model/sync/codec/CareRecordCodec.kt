package de.oswaldpitscheider.hivedirector.core.model.sync.codec

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.CombKind
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.orNullIfZero
import java.time.LocalTime
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int

// The records of the work on colonies: inspections, treatments, feedings, combs, tasks, events, templates, attachments and persons, written to and read from the sync file.

/** IN-14: the comb fields of inspections and inspection templates in format 21. */
internal val COMB_FIELDS = listOf("combsChange", "foundationChange", "broodCombsChange", "foodCombsChange")

/** CB-02: the synced fields of [CombChanges], in the order of [CombKind]. */
private val CHANGE_FIELDS = COMB_FIELDS + listOf("droneFramesChange", "honeySupersChange")

private fun CombChanges.json(): List<Pair<String, JsonPrimitive>> =
    CHANGE_FIELDS.zip(CombKind.entries).map { (field, kind) -> field to JsonPrimitive(get(kind).orNullIfZero()) }

private fun JsonObject.combChanges() = CombChanges.of(*CHANGE_FIELDS.map { intOrNull(it) }.toTypedArray())

internal fun fieldsOf(record: Inspection): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "hiveId" to record.hiveId.json(),
    "date" to record.date.json(),
    "strength" to JsonPrimitive(record.strength?.value),
    "broodFrames" to JsonPrimitive(record.broodFrames),
    "eggsSeen" to JsonPrimitive(record.eggsSeen),
    "openBroodSeen" to JsonPrimitive(record.openBroodSeen),
    "cappedBroodSeen" to JsonPrimitive(record.cappedBroodSeen),
    "queenSeen" to JsonPrimitive(record.queenSeen),
    "queenCells" to record.queenCells.json(),
    "queenlessSuspected" to JsonPrimitive(record.queenlessSuspected),
    "foodStores" to JsonPrimitive(record.foodStores?.value),
    "notes" to record.notes.json(),
    "personId" to record.personId.json(),
    "gentleness" to JsonPrimitive(record.gentleness?.halves),
    "calmness" to JsonPrimitive(record.calmness?.halves),
    "swarmTendency" to JsonPrimitive(record.swarmTendency?.halves),
)

internal fun decodeInspection(meta: RecordMeta, o: JsonObject) = Inspection(
    meta, o.uuid("colonyId"), o.uuidOrNull("hiveId"), o.date("date"), o.intOrNull("strength")?.let(::Scale1to5),
    o.intOrNull("broodFrames"), o.booleanOrNull("eggsSeen"), o.booleanOrNull("openBroodSeen"),
    o.booleanOrNull("cappedBroodSeen"), o.booleanOrNull("queenSeen"), o.codeOrNull("queenCells", QueenCells::fromCode),
    o.booleanOrNull("queenlessSuspected"), o.intOrNull("foodStores")?.let(::Scale1to5), o.stringOrNull("notes"),
    o.uuidOrNull("personId"), o.intOrNull("gentleness")?.let(::TraitScore), o.intOrNull("calmness")?.let(::TraitScore),
    o.intOrNull("swarmTendency")?.let(::TraitScore),
)

internal fun fieldsOf(record: Treatment): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "date" to record.date.json(),
    "endDate" to record.endDate.json(),
    "product" to record.product.json(),
    "dose" to record.dose.json(),
    "withdrawalDays" to JsonPrimitive(record.withdrawalDays),
    "notes" to record.notes.json(),
    "personId" to record.personId.json(),
    "purchaseId" to record.purchaseId.json(),
)

internal fun decodeTreatment(meta: RecordMeta, o: JsonObject) = Treatment(
    meta, o.uuid("colonyId"), o.date("date"), o.dateOrNull("endDate"), o.string("product"),
    o.stringOrNull("dose"), o.int("withdrawalDays"), o.stringOrNull("notes"), o.uuidOrNull("personId"),
    o.uuidOrNull("purchaseId"),
)

// Format 9 (TR-01): a purchase of a medicine.
internal fun fieldsOf(record: MedicinePurchase): List<Pair<String, JsonElement>> = listOf(
    "product" to record.product.json(),
    "activeIngredient" to record.activeIngredient.json(),
    "batchNumber" to record.batchNumber.json(),
    "purchasedOn" to record.purchasedOn.json(),
    "supplier" to record.supplier.json(),
    "quantity" to record.quantity.json(),
    "notes" to record.notes.json(),
)

internal fun decodeMedicinePurchase(meta: RecordMeta, o: JsonObject) = MedicinePurchase(
    meta, o.string("product"), o.stringOrNull("activeIngredient"), o.stringOrNull("batchNumber"), o.date("purchasedOn"),
    o.stringOrNull("supplier"), o.stringOrNull("quantity"), o.stringOrNull("notes"),
)

// Format 26 (FD-04): feed given to a colony, in the beekeeping file.
internal fun fieldsOf(record: Feeding): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "hiveId" to record.hiveId.json(),
    "date" to record.date.json(),
    "feed" to record.feed.json(),
    "unit" to record.unit.json(),
    "product" to record.product.json(),
    "amountMilli" to record.amountMilli.json(),
    "personId" to record.personId.json(),
    "notes" to record.notes.json(),
)

internal fun decodeFeeding(meta: RecordMeta, o: JsonObject) = Feeding(
    meta, o.uuid("colonyId"), o.uuidOrNull("hiveId"), o.date("date"), o.code("feed", FeedKind::fromCode),
    o.code("unit", FeedUnit::fromCode), o.stringOrNull("product"), o.intOrNull("amountMilli"), o.uuidOrNull("personId"),
    o.stringOrNull("notes"),
)

// Format 22 (CB-02): combs and boxes given and taken at a colony, in the beekeeping file.
internal fun fieldsOf(record: CombChange): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "hiveId" to record.hiveId.json(),
    "date" to record.date.json(),
) + record.changes.json() + listOf(
    "droneBroodCut" to JsonPrimitive(record.droneBroodCut),
    "personId" to record.personId.json(),
    "notes" to record.notes.json(),
)

internal fun decodeCombChange(meta: RecordMeta, o: JsonObject) = CombChange(
    meta, o.uuid("colonyId"), o.uuidOrNull("hiveId"), o.date("date"), o.combChanges(), o.boolean("droneBroodCut"),
    o.uuidOrNull("personId"), o.stringOrNull("notes"),
)

internal fun fieldsOf(record: Task): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "apiaryId" to record.apiaryId.json(),
    "dueDate" to record.dueDate.json(),
    "title" to record.title.json(),
    "personId" to record.personId.json(),
    "notes" to record.notes.json(),
    "doneAt" to record.doneAt.json(),
    "containerId" to record.containerId.json(),
    // Format 28 (RS-06).
    "rearingSeriesId" to record.rearingSeriesId.json(),
    "rearingStep" to record.rearingStep.json(),
)

internal fun decodeTask(meta: RecordMeta, o: JsonObject) = Task(
    meta, o.uuidOrNull("colonyId"), o.date("dueDate"), o.string("title"), o.stringOrNull("notes"),
    o.instantOrNull("doneAt"), o.uuidOrNull("apiaryId"), o.uuidOrNull("personId"), o.uuidOrNull("containerId"),
    o.uuidOrNull("rearingSeriesId"), o.codeOrNull("rearingStep", RearingStep::fromCode),
)

// Format 27 (CA-01): an event of the operation, in the beekeeping file.
internal fun fieldsOf(record: CalendarEvent): List<Pair<String, JsonElement>> = listOf(
    "title" to record.title.json(),
    "startDate" to record.startDate.json(),
    "endDate" to record.endDate.json(),
    "startTime" to record.startTime?.toString().json(),
    "apiaryId" to record.apiaryId.json(),
    "colonyId" to record.colonyId.json(),
    "notes" to record.notes.json(),
)

internal fun decodeCalendarEvent(meta: RecordMeta, o: JsonObject) = CalendarEvent(
    meta, o.string("title"), o.date("startDate"), o.dateOrNull("endDate"), o.stringOrNull("startTime")?.let(LocalTime::parse),
    o.uuidOrNull("apiaryId"), o.uuidOrNull("colonyId"), o.stringOrNull("notes"),
)

// Format 5 (TP-01): every field of every kind; fields of another kind are null.
internal fun fieldsOf(record: Template): List<Pair<String, JsonElement>> {
    val treatment = record.content as? TemplateContent.Treatment
    val task = record.content as? TemplateContent.Task
    val inspection = record.content as? TemplateContent.Inspection
    val feeding = record.content as? TemplateContent.Feeding
    return listOf(
        "kind" to record.kind.json(),
        "name" to record.name.json(),
        "position" to JsonPrimitive(record.position),
        "quickAction" to JsonPrimitive(record.quickAction),
        "product" to (treatment?.product ?: feeding?.product).json(),
        "dose" to treatment?.dose.json(),
        "lengthDays" to JsonPrimitive(treatment?.lengthDays),
        "withdrawalDays" to JsonPrimitive(treatment?.withdrawalDays),
        "title" to task?.title.json(),
        "dueInDays" to JsonPrimitive(task?.dueInDays),
        "personId" to task?.personId.json(),
        "strength" to JsonPrimitive(inspection?.strength?.value),
        "broodFrames" to JsonPrimitive(inspection?.broodFrames),
        "eggsSeen" to JsonPrimitive(inspection?.eggsSeen),
        "openBroodSeen" to JsonPrimitive(inspection?.openBroodSeen),
        "cappedBroodSeen" to JsonPrimitive(inspection?.cappedBroodSeen),
        "queenSeen" to JsonPrimitive(inspection?.queenSeen),
        "queenCells" to inspection?.queenCells.json(),
        "queenlessSuspected" to JsonPrimitive(inspection?.queenlessSuspected),
        "foodStores" to JsonPrimitive(inspection?.foodStores?.value),
        "notes" to record.content.notes.json(),
        "gentleness" to JsonPrimitive(inspection?.gentleness?.halves),
        "calmness" to JsonPrimitive(inspection?.calmness?.halves),
        "swarmTendency" to JsonPrimitive(inspection?.swarmTendency?.halves),
        // Format 26 (FD-12)
        "feed" to feeding?.feed.json(),
        "unit" to feeding?.unit.json(),
        "amountMilli" to JsonPrimitive(feeding?.amountMilli),
    )
}

internal fun decodeTemplate(meta: RecordMeta, o: JsonObject) = Template(
    meta, o.string("name"), o.int("position"), o.boolean("quickAction"),
    when (o.code("kind", TemplateKind::fromCode)) {
        TemplateKind.TREATMENT -> TemplateContent.Treatment(
            o.string("product"), o.stringOrNull("dose"), o.intOrNull("lengthDays"), o.intOrNull("withdrawalDays"),
            o.stringOrNull("notes"),
        )
        TemplateKind.TASK -> TemplateContent.Task(o.string("title"), o.int("dueInDays"), o.uuidOrNull("personId"), o.stringOrNull("notes"))
        TemplateKind.INSPECTION -> TemplateContent.Inspection(
            o.intOrNull("strength")?.let(::Scale1to5), o.intOrNull("broodFrames"), o.booleanOrNull("eggsSeen"),
            o.booleanOrNull("openBroodSeen"), o.booleanOrNull("cappedBroodSeen"), o.booleanOrNull("queenSeen"),
            o.codeOrNull("queenCells", QueenCells::fromCode), o.booleanOrNull("queenlessSuspected"),
            o.intOrNull("foodStores")?.let(::Scale1to5), o.stringOrNull("notes"),
            o.intOrNull("gentleness")?.let(::TraitScore), o.intOrNull("calmness")?.let(::TraitScore),
            o.intOrNull("swarmTendency")?.let(::TraitScore),
        )
        TemplateKind.FEEDING -> TemplateContent.Feeding(
            o.code("feed", FeedKind::fromCode), o.codeOrNull("unit", FeedUnit::fromCode), o.stringOrNull("product"),
            o.intOrNull("amountMilli"), o.stringOrNull("notes"),
        )
    },
)

// Format 9 (AT-04): a photo or a receipt; the file is next to the sync file.
internal fun fieldsOf(record: Attachment): List<Pair<String, JsonElement>> = listOf(
    "inspectionId" to record.inspectionId.json(),
    "purchaseId" to record.purchaseId.json(),
    "analysisId" to record.analysisId.json(),
    "bookingId" to record.bookingId.json(),
    "koerungId" to record.koerungId.json(),
    "kind" to record.kind.code.json(),
    "hash" to record.hash.json(),
    "mimeType" to record.mimeType.json(),
    "sizeBytes" to JsonPrimitive(record.sizeBytes),
    "fileName" to record.fileName.json(),
    "position" to JsonPrimitive(record.position),
)

internal fun decodeAttachment(meta: RecordMeta, o: JsonObject) = Attachment(
    meta, o.uuidOrNull("inspectionId"), o.uuidOrNull("purchaseId"), o.code("kind", AttachmentKind::fromCode), o.string("hash"),
    o.string("mimeType"), o.int("sizeBytes"), o.stringOrNull("fileName"), o.int("position"), o.uuidOrNull("analysisId"),
    o.uuidOrNull("bookingId"), o.uuidOrNull("koerungId"),
)

internal fun fieldsOf(record: Person): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "active" to JsonPrimitive(record.active),
)

internal fun decodePerson(meta: RecordMeta, o: JsonObject) = Person(meta, o.string("name"), o.boolean("active"))
