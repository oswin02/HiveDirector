package de.oswaldpitscheider.hivedirector.core.model.diagnostics

import kotlinx.coroutines.flow.Flow
import java.time.Duration
import java.time.Instant

/** Where an error happened; the label is shown in the English report (ER-01). */
enum class ErrorArea(val label: String) {
    SYNC("Sync"),
    SYNC_FOLDER("Sync folder"),
    LABELS("Labels"),
    SHORT_LINK("Short link"),
    ATTACHMENTS("Attachments"),
    REGISTER("Treatment register"),
    TIME("Time tracking"),
    LOGBOOK("Logbook"),
    HARVEST("Honey harvest"),
    NOTIFICATIONS("Notifications"),
    CONTACTS("Contacts"),
    MONEY("Income and expenses"),
    SALES("Sales"),
    EVALUATIONS("Evaluations"),
    WEATHER("Weather data"),
    MANUAL("User manual"),
    CRASH("Crash"),
    MAP("Map"),
}

/** One logged error (ER-01), with addresses already replaced (ER-02). */
data class ErrorEntry(
    val at: Instant,
    val appVersion: String,
    val area: ErrorArea,
    /** The exception's class name, or "Problem" for a failure without an exception. */
    val kind: String,
    val message: String?,
    /** The lines after the first one of the stack trace, causes included; empty for a problem. */
    val stackTrace: String,
)

/** One step of the trail (ER-08): what was done, never with content of records. */
data class TrailEntry(val at: Instant, val action: String)

/** Everything in the log, with its limits (ER-04, ER-08). */
data class ErrorLogContent(val errors: List<ErrorEntry> = emptyList(), val trail: List<TrailEntry> = emptyList()) {

    fun withError(entry: ErrorEntry, now: Instant): ErrorLogContent = copy(errors = errors + entry).pruned(now)

    fun withStep(entry: TrailEntry): ErrorLogContent = copy(trail = (trail + entry).takeLast(MAX_STEPS))

    /** Drops errors older than [MAX_AGE] and keeps the newest [MAX_ERRORS]; the trail is kept. */
    fun pruned(now: Instant): ErrorLogContent {
        val oldest = now.minus(MAX_AGE)
        return copy(errors = errors.filterNot { it.at.isBefore(oldest) }.takeLast(MAX_ERRORS))
    }

    companion object {
        val EMPTY = ErrorLogContent()
        const val MAX_ERRORS = 200
        val MAX_AGE: Duration = Duration.ofDays(30)
        const val MAX_STEPS = 50
    }
}

/**
 * The error log on the device (ADR 0030). Every place that catches an error reports it here.
 * Reporting never throws and never waits for the file, except for a crash, which is written before the app ends.
 */
interface ErrorLog {
    val content: Flow<ErrorLogContent>

    fun error(area: ErrorArea, error: Throwable)

    /** A failure without an exception, e.g. a damaged sync file. */
    fun problem(area: ErrorArea, description: String)

    /** A step of the trail (ER-08); use [Steps] for the wording. */
    fun step(action: String)

    /** ER-06: removes the errors and the trail. */
    suspend fun clear()
}
