package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskText
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import java.time.LocalDate

internal val TEXTS = RearingTaskTexts { step, series -> RearingTaskText("${step.code} $series", "notes") }

internal fun series(name: String, graft: String) = RearingSeries(testMeta(), name, LocalDate.parse(graft))
