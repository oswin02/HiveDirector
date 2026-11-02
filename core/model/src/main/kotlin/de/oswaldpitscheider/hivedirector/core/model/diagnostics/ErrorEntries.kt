package de.oswaldpitscheider.hivedirector.core.model.diagnostics

import java.time.Instant

/** Builds log entries from errors, with addresses replaced (ER-01, ER-02). */
object ErrorEntries {
    /** Lines of stack frames kept per error and per cause; enough to see where it came from, and 200 entries stay small. */
    const val MAX_FRAMES = 25

    /** Causes followed at most; guards against cycles. */
    private const val MAX_CAUSES = 5

    fun of(area: ErrorArea, error: Throwable, at: Instant, appVersion: String): ErrorEntry = ErrorEntry(
        at = at,
        appVersion = appVersion,
        area = area,
        kind = kind(error),
        message = error.message?.let(Redaction::redact),
        stackTrace = trace(error),
    )

    /** The frames of [error], then each cause with its own frames, so a deep trace cannot hide the cause. */
    private fun trace(error: Throwable): String = buildList {
        generateSequence(error) { it.cause }.take(MAX_CAUSES + 1).forEachIndexed { index, throwable ->
            if (index > 0) add("Caused by: " + listOfNotNull(kind(throwable), throwable.message).joinToString(": "))
            val frames = throwable.stackTrace
            frames.take(MAX_FRAMES).forEach { add("\tat $it") }
            if (frames.size > MAX_FRAMES) add("\t... ${frames.size - MAX_FRAMES} more")
        }
    }.joinToString("\n").let(Redaction::redact)

    private fun kind(error: Throwable) = error::class.qualifiedName ?: error.javaClass.name

    fun problem(area: ErrorArea, description: String, at: Instant, appVersion: String): ErrorEntry =
        ErrorEntry(at, appVersion, area, kind = PROBLEM, message = Redaction.redact(description), stackTrace = "")

    const val PROBLEM = "Problem"
}

/** Replaces folder and file addresses, paths and e-mail addresses by placeholders (ER-02). */
object Redaction {
    private val address = Regex("""\b(?:content|file)://[^\s'"()]*""")
    private val email = Regex("""[\w.+-]+@[\w-]+(?:\.[\w-]+)+""")

    // An absolute path of at least two parts, e.g. /storage/emulated/0/x.pdf; stack trace lines have none.
    private val path = Regex("""(?<![\w.:/<])/[\w.%-]+(?:/[^\s:;,'"()]*)+""")

    fun redact(text: String): String = text
        .replace(address, "<address>")
        .replace(email, "<e-mail>")
        .replace(path, "<path>")
}
