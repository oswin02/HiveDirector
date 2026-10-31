package de.oswaldpitscheider.hivedirector.feature.hives

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** "Today" of the fake repositories. */
val TODAY: LocalDate = LocalDate.parse("2026-10-31")

fun testMeta(id: UUID = UUID.randomUUID()): RecordMeta =
    RecordMeta.create(id, Instant.parse("2026-10-31T10:00:00Z"), UUID(0, 1))

fun apiary(name: String, locationText: String? = null): Apiary =
    Apiary(meta = testMeta(), name = name, locationText = locationText)

fun hive(number: String, name: String? = null, status: HiveStatus = HiveStatus.ACTIVE, apiaryId: UUID? = null): Hive =
    Hive(meta = testMeta(), number = HiveNumber(number), name = name, status = status, apiaryId = apiaryId)

fun colony(name: String, status: ColonyStatus = ColonyStatus.ACTIVE, queenYear: Int? = null): Colony =
    Colony(meta = testMeta(), name = name, status = status, queenYear = queenYear)

fun placement(colony: Colony, hive: Hive, from: String, to: String? = null): ColonyPlacement =
    ColonyPlacement(
        meta = testMeta(),
        colonyId = colony.meta.id,
        hiveId = hive.meta.id,
        from = LocalDate.parse(from),
        to = to?.let(LocalDate::parse),
    )
