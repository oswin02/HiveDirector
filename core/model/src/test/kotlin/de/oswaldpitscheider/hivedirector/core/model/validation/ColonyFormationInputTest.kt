package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// CF-04, CF-06, CF-09: what a formation needs and what it drops.
class ColonyFormationInputTest {
    private val today = LocalDate.parse("2026-11-19")
    private val meta = RecordMeta.create(UUID.randomUUID(), Instant.parse("2026-11-19T10:00:00Z"), UUID.randomUUID())
    private val colonyId = UUID.randomUUID()
    private val mother = UUID.randomUUID()

    private fun input(
        kind: FormationKind = FormationKind.BROOD_SPLIT,
        date: String = "2026-06-01",
        motherColonyId: UUID? = mother,
        brood: Int? = null,
        food: Int? = null,
        queenGiven: QueenGiven = QueenGiven.NONE,
        queenId: UUID? = null,
        source: String? = null,
        notes: String? = null,
    ) = ColonyFormationInput(kind, LocalDate.parse(date), motherColonyId, brood, food, queenGiven, queenId, source, notes)

    private fun errors(input: ColonyFormationInput) = (input.toEntity(meta, colonyId, today) as? Validated.Invalid)?.errors.orEmpty()

    private fun formation(input: ColonyFormationInput): ColonyFormation = (input.toEntity(meta, colonyId, today) as Validated.Valid).value

    @Test
    fun `CF-09 a split with its mother colony, combs and queen is saved as a formation of the new colony`() {
        val queen = UUID.randomUUID()

        val saved = formation(input(brood = 3, food = 2, queenGiven = QueenGiven.QUEEN, queenId = queen, notes = " strong "))

        assertEquals(colonyId, saved.colonyId)
        assertEquals(colonyId, saved.parentId)
        assertEquals(mother, saved.motherColonyId)
        assertEquals(3, saved.broodFrames)
        assertEquals(2, saved.foodFrames)
        assertEquals(queen, saved.queenId)
        assertEquals("strong", saved.notes)
    }

    @Test
    fun `CF-04 the date is not in the future`() {
        assertEquals(setOf(ValidationError.DATE_IN_FUTURE), errors(input(date = "2026-11-20")))
    }

    @Test
    fun `CF-04 a split needs its mother colony, a swarm caught may have one, a purchase has none`() {
        assertEquals(setOf(ValidationError.FORMATION_MOTHER_MISSING), errors(input(motherColonyId = null)))
        assertEquals(setOf(ValidationError.FORMATION_MOTHER_MISSING), errors(input(kind = FormationKind.MERGE, motherColonyId = null)))
        assertTrue(errors(input(kind = FormationKind.SWARM_CAUGHT, motherColonyId = null)).isEmpty())
        assertEquals(mother, formation(input(kind = FormationKind.SWARM_CAUGHT)).motherColonyId)
        // The mother colony of a purchase is dropped: the form does not ask for it.
        assertNull(formation(input(kind = FormationKind.PURCHASED)).motherColonyId)
        assertNull(formation(input(kind = FormationKind.PACKAGE)).motherColonyId)
    }

    @Test
    fun `CF-04 the combs are 0 to 30 and only a split has them`() {
        assertTrue(errors(input(brood = 0, food = 30)).isEmpty())
        assertEquals(setOf(ValidationError.FORMATION_FRAMES_OUT_OF_RANGE), errors(input(brood = 31)))
        assertEquals(setOf(ValidationError.FORMATION_FRAMES_OUT_OF_RANGE), errors(input(food = -1)))
        val swarm = formation(input(kind = FormationKind.SWARM_CAUGHT, brood = 3, food = 2))
        assertNull(swarm.broodFrames)
        assertNull(swarm.foodFrames)
    }

    @Test
    fun `CF-04 the source of a purchase has up to 60 characters, other kinds drop it`() {
        assertEquals("Imker Huber", formation(input(kind = FormationKind.PURCHASED, motherColonyId = null, source = " Imker Huber ")).source)
        assertEquals(setOf(ValidationError.FORMATION_SOURCE_TOO_LONG), errors(input(kind = FormationKind.PACKAGE, motherColonyId = null, source = "x".repeat(61))))
        assertNull(formation(input(kind = FormationKind.BROOD_SPLIT, source = "Huber")).source)
        assertNull(formation(input(kind = FormationKind.PURCHASED, motherColonyId = null, source = "  ")).source)
    }

    @Test
    fun `CF-06 a queen is named only with the choice QUEEN`() {
        val queen = UUID.randomUUID()

        assertNull(formation(input(queenGiven = QueenGiven.CELL, queenId = queen)).queenId)
        assertEquals(queen, formation(input(queenGiven = QueenGiven.QUEEN, queenId = queen)).queenId)
        // QUEEN without a queen is fine here: the repository makes a new queen for it (CF-06).
        assertNull(formation(input(queenGiven = QueenGiven.QUEEN)).queenId)
    }

    @Test
    fun `RS-32 a rearing series is named only with a queen cell`() {
        val series = UUID.randomUUID()

        assertEquals(series, formation(input(queenGiven = QueenGiven.CELL).copy(rearingSeriesId = series)).rearingSeriesId)
        assertNull(formation(input(queenGiven = QueenGiven.NONE).copy(rearingSeriesId = series)).rearingSeriesId)
    }
}
