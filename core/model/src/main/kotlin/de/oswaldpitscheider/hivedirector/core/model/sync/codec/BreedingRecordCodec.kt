package de.oswaldpitscheider.hivedirector.core.model.sync.codec

import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int

// The records of queens, breeding tests and assessments and colony formations, written to and read from the sync file.

// Format 14 (QN-01, QN-10): the queens and their assignments, in the beekeeping file.
internal fun fieldsOf(record: Queen): List<Pair<String, JsonElement>> = listOf(
    "studbookNumber" to record.studbookNumber.json(),
    "year" to record.year.json(),
    "marked" to record.marked.json(),
    "clipped" to record.clipped.json(),
    "breed" to record.breed.json(),
    "line" to record.line.json(),
    "origin" to record.origin.json(),
    "status" to record.status.json(),
    "statusDate" to record.statusDate.json(),
    "motherId" to record.motherId.json(),
    "motherText" to record.motherText.json(),
    "father" to record.father.json(),
    "fatherQueenId" to record.fatherQueenId.json(),
    "fatherText" to record.fatherText.json(),
    "mating" to record.mating.json(),
    "matingPlace" to record.matingPlace.json(),
    "matingDate" to record.matingDate.json(),
    "notes" to record.notes.json(),
    // Format 28 (RS-17).
    "rearingSeriesId" to record.rearingSeriesId.json(),
)

internal fun decodeQueen(meta: RecordMeta, o: JsonObject) = Queen(
    meta, o.stringOrNull("studbookNumber"), o.intOrNull("year"), o.booleanOrNull("marked"), o.booleanOrNull("clipped"),
    o.codeOrNull("breed", QueenBreed::fromCode), o.stringOrNull("line"), o.codeOrNull("origin", QueenOrigin::fromCode),
    o.code("status", QueenStatus::fromCode), o.dateOrNull("statusDate"), o.uuidOrNull("motherId"), o.stringOrNull("motherText"),
    o.codeOrNull("father", QueenFather::fromCode), o.uuidOrNull("fatherQueenId"), o.stringOrNull("fatherText"),
    o.codeOrNull("mating", QueenMating::fromCode), o.stringOrNull("matingPlace"), o.dateOrNull("matingDate"), o.stringOrNull("notes"),
    o.uuidOrNull("rearingSeriesId"),
)

internal fun fieldsOf(record: QueenAssignment): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "queenId" to record.queenId.json(),
    "from" to record.from.json(),
    "to" to record.to.json(),
)

internal fun decodeQueenAssignment(meta: RecordMeta, o: JsonObject) = QueenAssignment(meta, o.uuid("colonyId"), o.uuid("queenId"), o.date("from"), o.dateOrNull("to"))

// Format 15 (BT-09, BT-10): the Varroa tests, in the beekeeping file.
internal fun fieldsOf(record: NeedleTest): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "date" to record.date.json(),
    "cellsTested" to JsonPrimitive(record.cellsTested),
    "cellsCleared" to JsonPrimitive(record.cellsCleared),
)

internal fun decodeNeedleTest(meta: RecordMeta, o: JsonObject) = NeedleTest(meta, o.uuid("colonyId"), o.date("date"), o.int("cellsTested"), o.int("cellsCleared"))

internal fun fieldsOf(record: SugarTest): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "date" to record.date.json(),
    "grossWeightTenths" to JsonPrimitive(record.grossWeightTenths),
    "emptyWeightTenths" to JsonPrimitive(record.emptyWeightTenths),
    "mites" to JsonPrimitive(record.mites),
)

internal fun decodeSugarTest(meta: RecordMeta, o: JsonObject) = SugarTest(
    meta, o.uuid("colonyId"), o.date("date"), o.int("grossWeightTenths"), o.int("emptyWeightTenths"), o.int("mites"),
)

// Format 17 (BT-06): the yearly breeding assessment, in the beekeeping file.
internal fun fieldsOf(record: BreedingAssessment): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "year" to JsonPrimitive(record.year),
    "springDevelopment" to JsonPrimitive(record.springDevelopment?.halves),
    "earlyFlowStrength" to JsonPrimitive(record.earlyFlowStrength?.halves),
    "winteringIn" to JsonPrimitive(record.winteringIn),
    "winteringOut" to JsonPrimitive(record.winteringOut),
)

internal fun decodeBreedingAssessment(meta: RecordMeta, o: JsonObject) = BreedingAssessment(
    meta, o.uuid("colonyId"), o.int("year"), o.intOrNull("springDevelopment")?.let(::TraitScore),
    o.intOrNull("earlyFlowStrength")?.let(::TraitScore), o.intOrNull("winteringIn"), o.intOrNull("winteringOut"),
)

// Format 18 (KO-01): the Körung result of a queen, in the beekeeping file.
internal fun fieldsOf(record: KoerungResult): List<Pair<String, JsonElement>> = listOf(
    "queenId" to record.queenId.json(),
    "date" to record.date.json(),
    "kind" to record.kind.code.json(),
    "workers" to JsonPrimitive(record.workers),
    "drones" to JsonPrimitive(record.drones),
    "cubitalIndexHundredths" to JsonPrimitive(record.cubitalIndexHundredths),
    "hantelIndexHundredths" to JsonPrimitive(record.hantelIndexHundredths),
    "discoidalShiftHundredths" to JsonPrimitive(record.discoidalShiftHundredths),
    "counts" to JsonObject(record.counts.entries.sortedBy { it.key.code }.associate { it.key.code to JsonPrimitive(it.value) }),
)

internal fun decodeKoerungResult(meta: RecordMeta, o: JsonObject) = KoerungResult(
    meta, o.uuid("queenId"), o.date("date"), o.code("kind", KoerungKind::fromCode), o.intOrNull("workers"),
    o.intOrNull("drones"), o.intOrNull("cubitalIndexHundredths"), o.intOrNull("hantelIndexHundredths"), o.intOrNull("discoidalShiftHundredths"),
    (o["counts"] as? JsonObject).orEmpty().entries.mapNotNull { (code, value) -> KoerungCount.fromCode(code)?.let { it to (value as JsonPrimitive).int } }.toMap(),
)

// Format 20 (CF-09): how a colony was formed, in the beekeeping file.
internal fun fieldsOf(record: ColonyFormation): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "kind" to record.kind.code.json(),
    "date" to record.date.json(),
    "motherColonyId" to record.motherColonyId.json(),
    "broodFrames" to JsonPrimitive(record.broodFrames),
    "foodFrames" to JsonPrimitive(record.foodFrames),
    "queenGiven" to record.queenGiven.code.json(),
    "queenId" to record.queenId.json(),
    "source" to record.source.json(),
    "notes" to record.notes.json(),
    // Format 28 (RS-32).
    "rearingSeriesId" to record.rearingSeriesId.json(),
)

internal fun decodeColonyFormation(meta: RecordMeta, o: JsonObject) = ColonyFormation(
    meta, o.uuid("colonyId"), o.code("kind", FormationKind::fromCode), o.date("date"), o.uuidOrNull("motherColonyId"),
    o.intOrNull("broodFrames"), o.intOrNull("foodFrames"), o.code("queenGiven", QueenGiven::fromCode), o.uuidOrNull("queenId"),
    o.stringOrNull("source"), o.stringOrNull("notes"), o.uuidOrNull("rearingSeriesId"),
)
