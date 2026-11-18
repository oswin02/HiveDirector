package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Treatment

/**
 * The reference data of a large operation ([large operations](docs/02-features/large-operations.md)): 100 apiaries,
 * 1500 hives, 1000 colonies with their queens and two years of records: 30,000 inspections, 3,000 treatments,
 * 3,000 placements and 200 tasks. Every colony lives in one of the first 1000 hives; hive i stands at apiary i mod 100.
 */
class ReferenceData {
    val apiaries: List<Apiary> = (1..100).map { apiary("Stand %03d".format(it)) }
    val hives: List<Hive> = (1..1500).map { hive("V-$it", apiaryId = apiaries[it % 100].meta.id) }
    val colonies: List<Colony> = (1..1000).map { colony("Volk $it") }
    val queens: List<Queen> = (1..1000).map { queen(year = 2023 + it % 4) }
    val queenAssignments: List<QueenAssignment> = colonies.mapIndexed { i, c -> queenAssignment(queens[i], c, "2025-04-01") }
    val placements: List<ColonyPlacement> =
        colonies.mapIndexed { i, c -> placement(c, hives[i], "2025-04-01") } +
            colonies.mapIndexed { i, c -> placement(c, hives[(i + 1000) % 1500], "2024-04-01", "2025-04-01") } +
            colonies.mapIndexed { i, c -> placement(c, hives[(i + 500) % 1500], "2023-04-01", "2024-04-01") }
    val inspections: List<Inspection> = colonies.flatMap { c ->
        (0 until 30).map { inspection(c, TODAY.minusDays(10L + it * 24).toString(), strength = 1 + it % 5) }
    }
    val treatments: List<Treatment> = colonies.flatMap { c ->
        (0 until 3).map { treatment(c, TODAY.minusDays(20L + it * 120).toString(), withdrawalDays = 14) }
    }
    val tasks: List<Task> = (1..200).map { task("Erinnerung $it", TODAY.plusDays(it % 40L).toString(), colonies[it]) }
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
