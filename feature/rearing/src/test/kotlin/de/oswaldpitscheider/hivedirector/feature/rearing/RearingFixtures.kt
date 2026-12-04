package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening
import java.time.DayOfWeek
import java.time.LocalTime
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskText
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import java.time.LocalDate

internal val TEXTS = RearingTaskTexts { step, series, _ -> RearingTaskText("${step.code} $series", "notes") }

/** A station open on Saturdays from 8 to 12, with a fee of 8 euro per mating nuc. */
internal fun saturdayStation(name: String = "Hochtal", seasonEnd: LocalDate? = null) = MatingStation(
    testMeta(), name, droneColony = "B12", seasonEnd = seasonEnd, feeCents = 800,
    openings = listOf(WeeklyOpening(DayOfWeek.SATURDAY, LocalTime.of(8, 0), LocalTime.of(12, 0))), notes = "No drones",
)

internal fun series(name: String, graft: String) = RearingSeries(testMeta(), name, LocalDate.parse(graft))
