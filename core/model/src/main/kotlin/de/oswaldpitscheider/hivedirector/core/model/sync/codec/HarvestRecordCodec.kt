package de.oswaldpitscheider.hivedirector.core.model.sync.codec

import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int

// The records of the honey harvest, written to and read from the sync file.

internal fun fieldsOf(record: HarvestBatch): List<Pair<String, JsonElement>> = listOf(
    "code" to record.code.json(),
    "date" to record.date.json(),
    "extractorName" to record.extractorName.json(),
    "honeyType" to record.honeyType.json(),
    "notes" to record.notes.json(),
    "containerId" to record.containerId.json(),
    "emptiedOn" to record.emptiedOn.json(),
    "qualityClass" to record.qualityClass.json(),
    "qualityMark" to JsonPrimitive(record.qualityMark),
)

internal fun decodeHarvestBatch(meta: RecordMeta, o: JsonObject) = HarvestBatch(
    meta, o.string("code"), o.date("date"), o.stringOrNull("extractorName"), o.stringOrNull("honeyType"),
    o.stringOrNull("notes"), o.uuidOrNull("containerId"), o.dateOrNull("emptiedOn"),
    o.codeOrNull("qualityClass", QualityClass::fromCode), o.boolean("qualityMark"),
)

internal fun fieldsOf(record: HarvestEntry): List<Pair<String, JsonElement>> = listOf(
    "batchId" to record.batchId.json(),
    "colonyId" to record.colonyId.json(),
    "amountGrams" to JsonPrimitive(record.amount.value),
)

internal fun decodeHarvestEntry(meta: RecordMeta, o: JsonObject) = HarvestEntry(meta, o.uuid("batchId"), o.uuidOrNull("colonyId"), Grams(o.int("amountGrams")))

// Format 6 (HV-12): honey taken from a colony before the extraction.
internal fun fieldsOf(record: HarvestRemoval): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "date" to record.date.json(),
    "combs" to record.combs.json(),
    "amountGrams" to record.amount?.value.json(),
    "amountEntered" to JsonPrimitive(record.amountEntered),
    "honeyType" to record.honeyType.json(),
    "personId" to record.personId.json(),
    "extractionId" to record.extractionId.json(),
)

internal fun decodeHarvestRemoval(meta: RecordMeta, o: JsonObject) = HarvestRemoval(
    meta, o.uuid("colonyId"), o.date("date"), o.intOrNull("combs"), o.intOrNull("amountGrams")?.let(::Grams),
    o.boolean("amountEntered"), o.stringOrNull("honeyType"), o.uuidOrNull("personId"), o.uuidOrNull("extractionId"),
)

// Format 6 (HV-22): one run of extracting combs.
internal fun fieldsOf(record: HarvestExtraction): List<Pair<String, JsonElement>> = listOf(
    "batchId" to record.batchId.json(),
    "date" to record.date.json(),
    "personId" to record.personId.json(),
    "amountGrams" to JsonPrimitive(record.amount.value),
    "waterMilli" to record.waterMilli.json(),
)

internal fun decodeHarvestExtraction(meta: RecordMeta, o: JsonObject) = HarvestExtraction(
    meta, o.uuid("batchId"), o.date("date"), o.uuidOrNull("personId"), Grams(o.int("amountGrams")), o.intOrNull("waterMilli"),
)

// Format 11 (HQ-03): a lab analysis of a batch.
internal fun fieldsOf(record: HarvestAnalysis): List<Pair<String, JsonElement>> = listOf(
    "batchId" to record.batchId.json(),
    "date" to record.date.json(),
    "lab" to record.lab.json(),
    "waterMilli" to record.waterMilli.json(),
    "hmfMilli" to record.hmfMilli.json(),
    "diastaseMilli" to record.diastaseMilli.json(),
    "sugarSumMilli" to record.sugarSumMilli.json(),
    "sucroseMilli" to record.sucroseMilli.json(),
    "insolubleMilli" to record.insolubleMilli.json(),
    "freeAcidsMilli" to record.freeAcidsMilli.json(),
    "conductivityMilli" to record.conductivityMilli.json(),
    "notes" to record.notes.json(),
)

internal fun decodeHarvestAnalysis(meta: RecordMeta, o: JsonObject) = HarvestAnalysis(
    meta, o.uuid("batchId"), o.date("date"), o.stringOrNull("lab"), o.intOrNull("waterMilli"), o.intOrNull("hmfMilli"),
    o.intOrNull("diastaseMilli"), o.intOrNull("sugarSumMilli"), o.intOrNull("sucroseMilli"), o.intOrNull("insolubleMilli"),
    o.intOrNull("freeAcidsMilli"), o.intOrNull("conductivityMilli"), o.stringOrNull("notes"),
)

// Format 11 (HQ-07): honey filled into jars.
internal fun fieldsOf(record: HarvestFilling): List<Pair<String, JsonElement>> = listOf(
    "batchId" to record.batchId.json(),
    "date" to record.date.json(),
    "jars" to JsonPrimitive(record.jars),
    "labelFrom" to record.labelFrom.json(),
    "labelTo" to record.labelTo.json(),
    "jarGrams" to record.jarGrams.json(),
    "jarItemId" to record.jarItemId.json(),
    "lidItemId" to record.lidItemId.json(),
    "labelItemId" to record.labelItemId.json(),
    "notes" to record.notes.json(),
)

internal fun decodeHarvestFilling(meta: RecordMeta, o: JsonObject) = HarvestFilling(
    meta, o.uuid("batchId"), o.date("date"), o.int("jars"), o.intOrNull("labelFrom"), o.intOrNull("labelTo"),
    o.intOrNull("jarGrams"), o.stringOrNull("notes"), o.uuidOrNull("jarItemId"), o.uuidOrNull("lidItemId"), o.uuidOrNull("labelItemId"),
)

// Format 11 (HQ-09): honey warmed to make it liquid again.
internal fun fieldsOf(record: HarvestLiquefaction): List<Pair<String, JsonElement>> = listOf(
    "batchId" to record.batchId.json(),
    "date" to record.date.json(),
    "honeyCelsius" to JsonPrimitive(record.honeyCelsius),
    "device" to record.device.json(),
    "deviceCelsius" to record.deviceCelsius.json(),
    "notes" to record.notes.json(),
)

internal fun decodeHarvestLiquefaction(meta: RecordMeta, o: JsonObject) = HarvestLiquefaction(
    meta, o.uuid("batchId"), o.date("date"), o.int("honeyCelsius"), o.stringOrNull("device"), o.intOrNull("deviceCelsius"),
    o.stringOrNull("notes"),
)

internal fun fieldsOf(record: HarvestCleaning): List<Pair<String, JsonElement>> = listOf(
    "date" to record.date.json(),
    "cleaned" to CleaningItem.join(record.cleaned).json(),
    "checked" to CleaningCheck.join(record.checked).json(),
    "agent" to record.agent.json(),
    "personId" to record.personId.json(),
    "notes" to record.notes.json(),
)

internal fun decodeHarvestCleaning(meta: RecordMeta, o: JsonObject) = HarvestCleaning(
    meta, o.date("date"), CleaningItem.parse(o.string("cleaned")), CleaningCheck.parse(o.string("checked")), o.stringOrNull("agent"),
    o.uuidOrNull("personId"), o.stringOrNull("notes"),
)

// Format 6 (HV-26): a container of honey.
internal fun fieldsOf(record: HarvestContainer): List<Pair<String, JsonElement>> = listOf("name" to record.name.json(), "typeId" to record.typeId.json())

internal fun decodeHarvestContainer(meta: RecordMeta, o: JsonObject) = HarvestContainer(meta, o.string("name"), o.uuidOrNull("typeId"))

// Format 7 (HV-28): a kind of container.
internal fun fieldsOf(record: ContainerType): List<Pair<String, JsonElement>> = listOf("name" to record.name.json(), "prefix" to record.prefix.json()) + record.labelSize.json()

internal fun decodeContainerType(meta: RecordMeta, o: JsonObject) = ContainerType(meta, o.string("name"), o.string("prefix"), o.labelSize())
