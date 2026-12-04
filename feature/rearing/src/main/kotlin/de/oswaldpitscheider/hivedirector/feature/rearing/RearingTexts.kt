package de.oswaldpitscheider.hivedirector.feature.rearing

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskText
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import javax.inject.Inject

/** RS-06: the title of a task names the step and the series, its notes are those of the step. */
internal class ResourceRearingTaskTexts @Inject constructor(@ApplicationContext private val context: Context) : RearingTaskTexts {
    override fun of(step: RearingStep, seriesName: String) = RearingTaskText(
        title = context.getString(R.string.rearing_task_title, context.getString(step.title()), seriesName),
        notes = step.notes()?.let(context::getString).orEmpty(),
    )
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class RearingTextsModule {
    @Binds
    abstract fun texts(impl: ResourceRearingTaskTexts): RearingTaskTexts
}
