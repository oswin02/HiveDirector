package de.oswaldpitscheider.hivedirector.core.model

/** The same record with other common fields, e.g. the winner of a merge or a restored child. */
@Suppress("UNCHECKED_CAST")
fun <T : SyncedRecord> T.withMeta(meta: RecordMeta): T = when (this as SyncedRecord) {
    is Apiary -> (this as Apiary).copy(meta = meta)
    is Hive -> (this as Hive).copy(meta = meta)
    is Colony -> (this as Colony).copy(meta = meta)
    is ColonyPlacement -> (this as ColonyPlacement).copy(meta = meta)
    is Inspection -> (this as Inspection).copy(meta = meta)
    is Treatment -> (this as Treatment).copy(meta = meta)
    is HarvestBatch -> (this as HarvestBatch).copy(meta = meta)
    is HarvestEntry -> (this as HarvestEntry).copy(meta = meta)
    is Person -> (this as Person).copy(meta = meta)
    is HiveStay -> (this as HiveStay).copy(meta = meta)
    is Task -> (this as Task).copy(meta = meta)
    is OwnHiveType -> (this as OwnHiveType).copy(meta = meta)
    is Template -> (this as Template).copy(meta = meta)
    is HiveTypeSetting -> (this as HiveTypeSetting).copy(meta = meta)
    is HarvestRemoval -> (this as HarvestRemoval).copy(meta = meta)
    is HarvestExtraction -> (this as HarvestExtraction).copy(meta = meta)
    is HarvestContainer -> (this as HarvestContainer).copy(meta = meta)
    is ContainerType -> (this as ContainerType).copy(meta = meta)
    is Attachment -> (this as Attachment).copy(meta = meta)
    is MedicinePurchase -> (this as MedicinePurchase).copy(meta = meta)
    is Vehicle -> (this as Vehicle).copy(meta = meta)
    is TimeEntry -> (this as TimeEntry).copy(meta = meta)
    is Trip -> (this as Trip).copy(meta = meta)
} as T
