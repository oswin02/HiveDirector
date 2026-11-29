package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLogContent
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Collections

/** Remembers what was reported; [content] is set by the test. Safe to call from any thread, like the real log. */
class FakeErrorLog : ErrorLog {
    val errors: MutableList<Pair<ErrorArea, Throwable>> = Collections.synchronizedList(mutableListOf())
    val problems: MutableList<Pair<ErrorArea, String>> = Collections.synchronizedList(mutableListOf())
    val steps: MutableList<String> = Collections.synchronizedList(mutableListOf())
    var cleared = 0
        private set

    override val content = MutableStateFlow(ErrorLogContent.EMPTY)

    override fun error(area: ErrorArea, error: Throwable) {
        errors += area to error
    }

    override fun problem(area: ErrorArea, description: String) {
        problems += area to description
    }

    override fun step(action: String) {
        steps += action
    }

    override suspend fun clear() {
        cleared++
        errors.clear()
        problems.clear()
        steps.clear()
        content.value = ErrorLogContent.EMPTY
    }
}
