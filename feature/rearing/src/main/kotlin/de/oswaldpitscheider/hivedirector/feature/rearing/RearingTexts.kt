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
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationVisit
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject

/** RS-06: the title of a task names the step and the series, its notes are those of the step or of the visit to the station (RS-28). */
internal class ResourceRearingTaskTexts @Inject constructor(@ApplicationContext private val context: Context) : RearingTaskTexts {
    override fun of(step: RearingStep, seriesName: String, visit: StationVisit?) = RearingTaskText(
        title = context.getString(R.string.rearing_task_title, context.getString(step.title()), seriesName),
        notes = visit?.let(::notesOf) ?: step.notes()?.let(context::getString).orEmpty(),
    )

    /** RS-28: the opening times of the day, the meeting point and the rules, as far as the station says them. */
    private fun notesOf(visit: StationVisit): String {
        val times = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(context.resources.configuration.locales[0])
        val hours = visit.hours.joinToString(", ") { context.getString(R.string.rearing_station_hours, times.format(it.from), times.format(it.to)) }
        return listOfNotNull(
            hours.takeIf { it.isNotEmpty() }?.let { context.getString(R.string.rearing_station_note_hours, it) },
            visit.meetingPoint?.let { context.getString(R.string.rearing_station_note_meeting, it) },
            visit.rules?.let { context.getString(R.string.rearing_station_note_rules, it) },
        ).joinToString("\n")
    }
}

/** RS-18: the notes of a queen made from a mating nuc name it. */
fun interface RearingQueenNotes {
    /** [nuc] is the hive or the free number of the nuc; null for a hive that is deleted. */
    fun of(nuc: String?): String
}

internal class ResourceRearingQueenNotes @Inject constructor(@ApplicationContext private val context: Context) : RearingQueenNotes {
    override fun of(nuc: String?): String =
        context.getString(R.string.rearing_queen_notes, nuc ?: context.getString(R.string.rearing_nuc_hive_deleted))
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class RearingTextsModule {
    @Binds
    abstract fun texts(impl: ResourceRearingTaskTexts): RearingTaskTexts

    @Binds
    abstract fun queenNotes(impl: ResourceRearingQueenNotes): RearingQueenNotes
}
