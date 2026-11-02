package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeReminderRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.RecordingDispatcher
import de.oswaldpitscheider.hivedirector.feature.reminders.due.DueItemsSource

/** The repositories behind the due items, in memory. */
class FakeDueData {
    val colonies = FakeColonyRepository()
    val inspections = FakeInspectionRepository()
    val treatments = FakeTreatmentRepository()
    val reminders = FakeReminderRepository()
    val settings = FakeSettingsRepository()
    val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    val computation = RecordingDispatcher()
    val source = DueItemsSource(colonies, inspections, treatments, reminders, settings, hives, computation)
}
