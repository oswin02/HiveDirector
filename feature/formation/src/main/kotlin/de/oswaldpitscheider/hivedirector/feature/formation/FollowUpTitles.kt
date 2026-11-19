package de.oswaldpitscheider.hivedirector.feature.formation

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.calculation.FollowUpTask
import javax.inject.Inject

/** CF-14: the text of a follow-up task, which names the colony. */
fun interface FollowUpTitles {
    fun of(task: FollowUpTask, colony: String): String
}

internal class ResourceFollowUpTitles @Inject constructor(@ApplicationContext private val context: Context) : FollowUpTitles {
    override fun of(task: FollowUpTask, colony: String): String = context.getString(
        when (task) {
            FollowUpTask.QUEEN_ACCEPTED -> R.string.formation_task_queen_accepted
            FollowUpTask.QUEEN_HATCHED -> R.string.formation_task_queen_hatched
            FollowUpTask.QUEEN_CELLS -> R.string.formation_task_queen_cells
            FollowUpTask.LOOK_FOR_EGGS -> R.string.formation_task_look_for_eggs
            FollowUpTask.COMBS_AND_FEEDING -> R.string.formation_task_combs_and_feeding
            FollowUpTask.QUEEN_BROOD_STORES -> R.string.formation_task_queen_brood_stores
            FollowUpTask.MERGED_COLONY -> R.string.formation_task_merged_colony
        },
        colony,
    )
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class FollowUpTitlesModule {
    @Binds
    abstract fun titles(impl: ResourceFollowUpTitles): FollowUpTitles
}
