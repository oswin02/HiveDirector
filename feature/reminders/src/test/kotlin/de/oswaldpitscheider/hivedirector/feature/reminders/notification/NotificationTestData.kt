package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import de.oswaldpitscheider.hivedirector.core.testing.FakeBreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.RecordingDispatcher
import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource

/** The repositories behind the due items, in memory. */
class FakeDueData {
    val colonies = FakeColonyRepository()
    val inspections = FakeInspectionRepository()
    val treatments = FakeTreatmentRepository()
    val tasks = FakeTaskRepository()
    val settings = FakeSettingsRepository()
    val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    val assessments = FakeBreedingAssessmentRepository()
    val events = FakeCalendarEventRepository()
    val view = FakeViewMode()
    val computation = RecordingDispatcher()
    val source = DueItemsSource(colonies, inspections, treatments, tasks, settings, hives, assessments, view, computation)
}
