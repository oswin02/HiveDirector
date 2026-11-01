package de.oswaldpitscheider.hivedirector.feature.reminders.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.ReminderScheduler
import de.oswaldpitscheider.hivedirector.feature.reminders.notification.AlarmReminderScheduler

@Module
@InstallIn(SingletonComponent::class)
internal interface RemindersModule {
    @Binds
    fun scheduler(impl: AlarmReminderScheduler): ReminderScheduler
}
