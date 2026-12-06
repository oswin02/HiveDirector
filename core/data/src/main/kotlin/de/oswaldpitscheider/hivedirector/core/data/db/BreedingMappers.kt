package de.oswaldpitscheider.hivedirector.core.data.db

import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.OpeningDate
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening
import java.time.DayOfWeek
import java.time.LocalDate

// Domain record ↔ table row. syncedVersion is device-local and exists only in the row.
// RS-01, RS-14, RS-23: queen rearing (database version 28).

fun Queen.toEntity(syncedVersion: Int?) = QueenEntity(
    meta.toColumns(syncedVersion), studbookNumber, year, marked, clipped, breed?.code, line, origin?.code, status.code, statusDate,
    motherId, motherText, father?.code, fatherQueenId, fatherText, mating?.code, matingPlace, matingDate, notes, rearingSeriesId,
)

fun QueenEntity.toDomain() = Queen(
    meta.toDomain(), studbookNumber, year, marked, clipped, breed?.let { decode(it, "queen breed", QueenBreed::fromCode) }, line,
    origin?.let { decode(it, "queen origin", QueenOrigin::fromCode) }, decode(status, "queen status", QueenStatus::fromCode), statusDate,
    motherId, motherText, father?.let { decode(it, "queen father", QueenFather::fromCode) }, fatherQueenId, fatherText,
    mating?.let { decode(it, "queen mating", QueenMating::fromCode) }, matingPlace, matingDate, notes, rearingSeriesId,
)

fun QueenAssignment.toEntity(syncedVersion: Int?) = QueenAssignmentEntity(meta.toColumns(syncedVersion), colonyId, queenId, from, to)

fun QueenAssignmentEntity.toDomain() = QueenAssignment(meta.toDomain(), colonyId, queenId, fromDate, toDate)

fun BreedingAssessment.toEntity(syncedVersion: Int?) = BreedingAssessmentEntity(
    meta.toColumns(syncedVersion), colonyId, year, springDevelopment?.halves, earlyFlowStrength?.halves, winteringIn, winteringOut,
)

fun BreedingAssessmentEntity.toDomain() = BreedingAssessment(
    meta.toDomain(), colonyId, year, springDevelopment?.let(::TraitScore), earlyFlowStrength?.let(::TraitScore), winteringIn, winteringOut,
)

fun KoerungResult.toEntity(syncedVersion: Int?) = KoerungResultEntity(
    meta.toColumns(syncedVersion), queenId, date, kind.code, workers, drones, cubitalIndexHundredths, hantelIndexHundredths,
    discoidalShiftHundredths, counts.entries.sortedBy { it.key.code }.joinToString(";") { "${it.key.code}=${it.value}" },
)

fun KoerungResultEntity.toDomain() = KoerungResult(
    meta.toDomain(), queenId, date, requireNotNull(KoerungKind.fromCode(kind)) { "Unknown Körung kind $kind" }, workers, drones,
    cubitalIndexHundredths, hantelIndexHundredths, discoidalShiftHundredths,
    counts.split(';').filter { it.isNotEmpty() }.mapNotNull { part ->
        val (code, value) = part.split('=', limit = 2).let { it[0] to it.getOrNull(1)?.toIntOrNull() }
        KoerungCount.fromCode(code)?.let { count -> value?.let { count to it } }
    }.toMap(),
)

fun ColonyFormation.toEntity(syncedVersion: Int?) = ColonyFormationEntity(
    meta.toColumns(syncedVersion), colonyId, kind.code, date, motherColonyId, broodFrames, foodFrames, queenGiven.code, queenId, source, notes,
    rearingSeriesId,
)

fun ColonyFormationEntity.toDomain() = ColonyFormation(
    meta.toDomain(), colonyId, requireNotNull(FormationKind.fromCode(kind)) { "Unknown formation kind $kind" }, date, motherColonyId, broodFrames, foodFrames,
    requireNotNull(QueenGiven.fromCode(queenGiven)) { "Unknown queen choice $queenGiven" }, queenId, source, notes, rearingSeriesId,
)

fun MatingStation.toEntity(syncedVersion: Int?) = MatingStationEntity(
    meta.toColumns(syncedVersion), name, number, droneColony, droneLine, seasonStart, seasonEnd,
    openings.joinToString(";") { "${it.weekday.value}@${it.from}-${it.to}" },
    openingDates.joinToString(";") { "${it.date}@${it.from}-${it.to}" },
    meetingPoint, feeCents, wardenName, wardenPhone, notes,
)

fun MatingStationEntity.toDomain() = MatingStation(
    meta.toDomain(), name, number, droneColony, droneLine, seasonStart, seasonEnd,
    parts(openings).map(::timed).map { (weekday, from, to) -> WeeklyOpening(DayOfWeek.of(weekday.toInt()), from, to) },
    parts(openingDates).map(::timed).map { (date, from, to) -> OpeningDate(LocalDate.parse(date), from, to) },
    meetingPoint, feeCents, wardenName, wardenPhone, notes,
)

fun RearingSeries.toEntity(syncedVersion: Int?) = RearingSeriesEntity(
    meta.toColumns(syncedVersion), name, graftDate, breederQueenId, breederText, starterColonyId, finisherColonyId,
    grafted, accepted, capped, hatched, laying, steps.joinToString(";") { "${it.step.code}:${it.day}:${if (it.on) 1 else 0}" },
    matingStationId, matingStationName, droneColony, cancelledDate, notes,
)

fun RearingSeriesEntity.toDomain() = RearingSeries(
    meta.toDomain(), name, graftDate, breederQueenId, breederText, starterColonyId, finisherColonyId, grafted, accepted, capped, hatched, laying,
    parts(steps).map { part ->
        val (code, day, on) = part.split(':')
        RearingStepPlan(decode(code, "rearing step", RearingStep::fromCode), day.toInt(), on == "1")
    },
    matingStationId, matingStationName, droneColony, cancelledDate, notes,
)

fun RearingCell.toEntity(syncedVersion: Int?) =
    RearingCellEntity(meta.toColumns(syncedVersion), seriesId, hiveId, label, givenDate, outcome.code, queenId)

fun RearingCellEntity.toDomain() =
    RearingCell(meta.toDomain(), seriesId, hiveId, label, givenDate, decode(outcome, "rearing outcome", RearingOutcome::fromCode), queenId)
