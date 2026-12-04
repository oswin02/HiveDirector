package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.FormedColony
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingSeriesRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskText
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.MatingStationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingCountsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingSeriesInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

/** RS-17, RS-18, RS-30, RS-32: the new queens of a rearing series. */
@RunWith(AndroidJUnit4::class)
class RoomRearingQueenRepositoryTest : DatabaseTest() {

    private val rearing by lazy { RoomRearingRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val made by lazy { RoomRearingQueenRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val queens by lazy { RoomQueenRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val formations by lazy { RoomColonyFormationRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val stations by lazy { RoomMatingStationRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val texts = RearingTaskTexts { step, series, _ -> RearingTaskText("${step.code} $series", "") }
    private val today = LocalDate.of(2026, 6, 15)
    private val graft = LocalDate.of(2026, 5, 20)

    private fun <T> WriteResult<T>.value(): T = (this as WriteResult.Saved).value

    private fun WriteResult<*>.errors() = (this as WriteResult.Rejected).errors

    private suspend fun series(input: RearingSeriesInput = RearingSeriesInput("2026-1", graft, breederText = "Hofer 12")): RearingSeries =
        rearing.create(RearingSeriesRequest(input, texts, null)).value()

    private suspend fun all(): List<Queen> = queens.observeAll().first()

    private suspend fun formed(series: RearingSeries?, date: LocalDate): FormedColony = formations.form(
        ColonyFormationRequest(ColonyFormationInput(FormationKind.PURCHASED, date, queenGiven = QueenGiven.CELL, rearingSeriesId = series?.meta?.id), "Ableger"),
    ).value()

    @Test
    fun `RS-17 queens are made from a series up to the number hatched, with no assignment`() = runTest {
        val mother = queens.create(QueenInput(year = 2024)).value()
        val series = series(RearingSeriesInput("2026-1", graft, breederQueenId = mother.meta.id, grafted = 10, counts = RearingCountsInput(hatched = 3)))

        val two = made.create(series.meta.id, 2).value()

        assertEquals(listOf(mother.meta.id, mother.meta.id), two.map { it.motherId })
        assertEquals(listOf(2026, 2026), two.map { it.year })
        assertEquals(listOf(series.meta.id, series.meta.id), two.map { it.rearingSeriesId })
        assertEquals(3, all().size)
        assertEquals(emptyList<Any>(), queens.observeAssignments().first())
        assertEquals(setOf(ValidationError.REARING_QUEENS_MORE_THAN_HATCHED), made.create(series.meta.id, 2).errors())
        queens.delete(two.first().meta.id)
        assertEquals(2, made.create(series.meta.id, 2).value().size)
    }

    @Test
    fun `RS-17 a rejected number or a deleted series makes no queen`() = runTest {
        val series = series()

        assertEquals(setOf(ValidationError.REARING_QUEENS_COUNT_OUT_OF_RANGE), made.create(series.meta.id, 101).errors())
        rearing.delete(series.meta.id)
        assertEquals(WriteResult.NotFound, made.create(series.meta.id, 1))
        assertEquals(emptyList<Queen>(), all())
    }

    @Test
    fun `RS-18 a laying nuc gets one queen, linked to it, with the notes that name it`() = runTest {
        val series = series()
        val nuc = rearing.addCells(series.meta.id, RearingNucsInput(emptyList(), listOf("K-1"), graft)).value().single()
        assertEquals(setOf(ValidationError.REARING_NUC_NOT_LAYING), made.createForNuc(nuc.meta.id, "Nuc K-1").errors())
        rearing.updateCell(nuc.meta.id, RearingNucInput(null, "K-1", graft, RearingOutcome.LAYING))
        later()

        val queen = made.createForNuc(nuc.meta.id, "Nuc K-1").value()

        assertEquals("Nuc K-1", queen.notes)
        assertEquals("Hofer 12", queen.motherText)
        val linked = rearing.observeCells(series.meta.id).first().single()
        assertEquals(queen.meta.id, linked.queenId)
        assertEquals(now, linked.meta.updatedAt)
        assertEquals(setOf(ValidationError.REARING_NUC_HAS_QUEEN), made.createForNuc(nuc.meta.id, "Nuc K-1").errors())
        queens.delete(queen.meta.id)
        assertEquals(series.meta.id, made.createForNuc(nuc.meta.id, "Nuc K-1").value().rearingSeriesId)
    }

    @Test
    fun `RS-30 queens carry the copied station name and drone colony also when the station was changed or deleted`() = runTest {
        val station = stations.create(MatingStationInput("Hochtal", droneColony = "B12")).value()
        val series = series(RearingSeriesInput("2026-1", graft, matingStationId = station.meta.id))
        stations.update(station.meta.id, MatingStationRequest(MatingStationInput("Tiefental", droneColony = "C7"), texts, null))
        stations.delete(station.meta.id)

        val queen = made.create(series.meta.id, 1).value().single()

        assertEquals(QueenMating.MATING_STATION, queen.mating)
        assertEquals("Hochtal", queen.matingPlace)
        assertEquals(QueenFather.DRONE_COLONY, queen.father)
        assertEquals("B12", queen.fatherText)
    }

    @Test
    fun `RS-32 a formation with a queen cell names the series and keeps it, a missing series is rejected`() = runTest {
        val series = series()
        val formed = formed(series, today)
        assertEquals(series.meta.id, formed.formation.rearingSeriesId)

        formations.update(formed.formation.meta.id, ColonyFormationInput(FormationKind.PURCHASED, today.minusDays(1)))
        assertEquals(series.meta.id, formations.observe(formed.formation.meta.id).first()?.rearingSeriesId)

        val rejected = formations.form(
            ColonyFormationRequest(ColonyFormationInput(FormationKind.PURCHASED, today, queenGiven = QueenGiven.CELL, rearingSeriesId = UUID(9, 9))),
        )
        assertEquals(setOf(ValidationError.REARING_SERIES_MISSING), rejected.errors())
    }

    @Test
    fun `RS-32 the colony gets a queen of the series, assigned from day 12, while it has none`() = runTest {
        val series = series()
        val formed = formed(series, graft.plusDays(10))

        val queen = made.createForColony(formed.colony.meta.id).value()

        assertEquals(series.meta.id, queen.rearingSeriesId)
        val assignment = queens.observeAssignments().first().single()
        assertEquals(queen.meta.id, assignment.queenId)
        assertEquals(formed.colony.meta.id, assignment.colonyId)
        assertEquals(graft.plusDays(12), assignment.from)
        assertEquals(setOf(ValidationError.REARING_COLONY_HAS_QUEEN), made.createForColony(formed.colony.meta.id).errors())
    }

    @Test
    fun `RS-32 a day still ahead assigns from today, and a colony without a series cell gets none`() = runTest {
        val series = series(RearingSeriesInput("2026-2", today.minusDays(5)))
        val formed = formed(series, today)

        made.createForColony(formed.colony.meta.id).value()

        assertEquals(today, queens.observeAssignments().first().single().from)
        assertEquals(WriteResult.NotFound, made.createForColony(formed(null, today).colony.meta.id))
    }

    @Test
    fun `RS-17 a rejected assignment keeps no queen, e g with the series gone`() = runTest {
        val series = series()
        val formed = formed(series, today)
        rearing.delete(series.meta.id)

        assertEquals(WriteResult.NotFound, made.createForColony(formed.colony.meta.id))
        assertNull(all().firstOrNull())
    }
}
