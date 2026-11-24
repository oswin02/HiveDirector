package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines
import java.time.LocalDate
import java.util.UUID

/**
 * The reference data of a large operation ([large operations](docs/02-features/large-operations.md)): 100 apiaries,
 * 1500 hives, 1000 colonies with their queens and ten years of records: 150,000 inspections, 15,000 treatments,
 * 11,000 placements and 200 tasks, and per year one harvest batch with an entry per colony, 5,000 time entries of
 * ten persons, 2,000 bookings and 1,000 sales. Every colony lives in one of the first 1000 hives; hive i stands at
 * apiary i mod 100.
 */
class ReferenceData(private val years: Int = YEARS) {
    val apiaries: List<Apiary> = (1..100).map { apiary("Stand %03d".format(it)) }
    val hives: List<Hive> = (1..1500).map { hive("V-$it", apiaryId = apiaries[it % 100].meta.id) }
    val colonies: List<Colony> = (1..1000).map { colony("Volk $it") }
    val queens: List<Queen> = (1..1000).map { queen(year = 2023 + it % 4) }
    val queenAssignments: List<QueenAssignment> = colonies.mapIndexed { i, c -> queenAssignment(queens[i], c, "2025-04-01") }

    /** One placement per colony and year, the current one open: `years + 1` of them. */
    val placements: List<ColonyPlacement> = (0..years).flatMap { k ->
        colonies.mapIndexed { i, c ->
            val from = "${2025 - k}-04-01"
            placement(c, hives[(i + 1000 * k) % 1500], from, if (k == 0) null else "${2026 - k}-04-01")
        }
    }
    val inspections: List<Inspection> = colonies.flatMap { c ->
        (0 until 15 * years).map { inspection(c, TODAY.minusDays(10L + it * 24).toString(), strength = 1 + it % 5) }
    }
    val treatments: List<Treatment> = colonies.flatMap { c ->
        (0 until 3 * years / 2).map { treatment(c, TODAY.minusDays(20L + it * 240).toString(), withdrawalDays = 14) }
    }
    val tasks: List<Task> = (1..200).map { task("Erinnerung $it", TODAY.plusDays(it % 40L).toString(), colonies[it]) }

    private val seasons: List<Int> = (0 until years).map { TODAY.year - it }

    /** One batch per year, harvested on 10 June. */
    val harvestBatches: List<HarvestBatch> = seasons.map { batch("L%02dA01".format(it % 100), "$it-06-10") }

    /** 15 kg of every colony in every batch. */
    val harvestEntries: List<HarvestEntry> = harvestBatches.flatMap { b -> colonies.map { HarvestEntry(testMeta(), b.meta.id, it.meta.id, Grams(15_000)) } }

    /** 5,000 hours entries per year of ten persons. */
    val timeEntries: List<TimeEntry> = seasons.flatMap { year ->
        (0 until 5_000).map {
            TimeEntry(testMeta(), UUID(9, (it % 10).toLong()), LocalDate.of(year, 1 + it % 10, 1 + it % 27), 60, ActivityType.entries[it % 9], colonyId = colonies[it % 1000].meta.id)
        }
    }

    /** 2,000 expenses per year. */
    val bookings: List<Booking> = seasons.flatMap { year ->
        (0 until 2_000).map { Booking(testMeta(), BookingType.EXPENSE, LocalDate.of(year, 1 + it % 10, 1 + it % 27), BookingCategory.MATERIAL, null, 1_000 + it) }
    }

    /** The one product all sales are of. */
    val jars: Product = product("Honig 500 g")

    /** 1,000 sales per year from that year's batch. */
    val sales: List<SaleWithLines> = harvestBatches.zip(seasons).flatMap { (b, year) ->
        (0 until 1_000).map { sale(jars, b.meta.id, 5, 800, "$year-07-%02d".format(1 + it % 28)) }
    }

    companion object {
        const val YEARS = 10
    }
}

/** The shortest of [runs] runs of [block] in milliseconds, after [warmUp] runs, so the JIT and the CPU have settled. */
fun fastestMillis(runs: Int = 5, warmUp: Int = 2, block: () -> Unit): Long {
    repeat(warmUp) { block() }
    return (1..runs).minOf {
        val start = System.nanoTime()
        block()
        (System.nanoTime() - start) / 1_000_000
    }
}
