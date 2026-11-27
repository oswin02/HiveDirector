package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** Skipping due inspections and the device switch for inspection reminders (RM-42 to RM-45, ADR 0087). */
class InspectionReminders @Inject constructor(
    private val source: DueItemsSource,
    private val colonies: ColonyRepository,
    private val settings: SettingsRepository,
) {
    /** RM-42: each colony counts as inspected on [today]; without an inspection record. */
    suspend fun skip(colonyIds: List<UUID>, today: LocalDate) {
        if (colonyIds.isNotEmpty()) colonies.skipInspections(colonyIds, today)
    }

    /** RM-44, RM-45: switching on first acknowledges what is due, so no flood of overdue colonies appears. */
    suspend fun setOn(on: Boolean, today: LocalDate) {
        if (on) skip(source.inspectionsDue(today), today)
        settings.setInspectionReminders(on)
    }
}
