package de.oswaldpitscheider.hivedirector.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.CalendarFocus
import de.oswaldpitscheider.hivedirector.core.model.DueFilter
import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Singleton

/** The one source of due items that the due overview, the daily notification and the calendar share (CA-10). */
@Module
@InstallIn(SingletonComponent::class)
object DueItemsModule {
    @Provides
    fun dueItemsSource(
        colonies: ColonyRepository,
        inspections: InspectionRepository,
        treatments: TreatmentRepository,
        tasks: TaskRepository,
        settings: SettingsRepository,
        hives: HiveRepository,
        assessments: BreedingAssessmentRepository,
        view: ViewMode,
        @ComputationDispatcher computation: CoroutineDispatcher,
    ): DueItemsSource = DueItemsSource(colonies, inspections, treatments, tasks, settings, hives, assessments, view, computation)

    /** One filter for the due overview and the calendar (CA-14). */
    @Provides
    @Singleton
    fun dueFilter(): DueFilter = DueFilter()

    /** CA-05: the daily notification asks the calendar to show today. */
    @Provides
    @Singleton
    fun calendarFocus(): CalendarFocus = CalendarFocus()
}
