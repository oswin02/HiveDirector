package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Task
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** WA-16, WA-17: done tasks of the last days, and tasks created together for several colonies of one apiary (ADR 0041). */
object TaskGroups {
    /** WA-16: how many days, today included, count as recently done. */
    const val RECENT_DAYS = 14L

    /** What the tasks of one group share; done tasks also the day they were done (WA-17). */
    data class Key(val title: String, val dueDate: LocalDate, val personId: UUID?, val apiaryId: UUID, val doneOn: LocalDate?)

    /**
     * The key a task is grouped by, or null for a task that is never grouped: one without a colony, one about an
     * apiary, or one whose colony stands at no apiary. [apiaryOf] maps a colony to the apiary of its hive.
     */
    fun key(task: Task, apiaryOf: Map<UUID, UUID>, zone: ZoneId): Key? {
        val colonyId = task.colonyId ?: return null
        if (task.apiaryId != null) return null
        val apiaryId = apiaryOf[colonyId] ?: return null
        return Key(task.title, task.dueDate, task.personId, apiaryId, task.doneAt?.atZone(zone)?.toLocalDate())
    }

    /** The tasks in groups of equal keys, each group where its first task is; a task without partners is a group of one. */
    fun group(tasks: List<Task>, apiaryOf: Map<UUID, UUID>, zone: ZoneId): List<List<Task>> =
        groupBy(tasks) { key(it, apiaryOf, zone) }

    /** The same for any rows that carry a task's key. */
    fun <T> groupBy(items: List<T>, key: (T) -> Key?): List<List<T>> {
        val byKey = items.mapNotNull { item -> key(item)?.let { it to item } }.groupBy({ it.first }, { it.second })
        val shown = mutableSetOf<Key>()
        return items.mapNotNull { item ->
            val k = key(item) ?: return@mapNotNull listOf(item)
            if (!shown.add(k)) null else byKey.getValue(k)
        }
    }

    /** WA-16, RM-46: the [done] tasks done in the last [days] days, counted by the day of their `doneAt`, in their order. */
    fun recentlyDone(done: List<Task>, today: LocalDate, zone: ZoneId, days: Int = RECENT_DAYS.toInt()): List<Task> {
        val first = today.minusDays(days - 1L)
        return done.filter { task -> task.doneAt?.atZone(zone)?.toLocalDate()?.let { it >= first } == true }
    }
}
