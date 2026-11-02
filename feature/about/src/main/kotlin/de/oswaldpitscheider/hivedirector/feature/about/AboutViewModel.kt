package de.oswaldpitscheider.hivedirector.feature.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorReport
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ReportDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AboutState(
    val loading: Boolean = true,
    val versionName: String = "",
    val licenseText: String = "",
    val libraries: List<ThirdPartyLibrary> = emptyList(),
    val errorCount: Int = 0,
)

/**
 * AB-02–AB-04: version, license and libraries, read once; the library list is parsed off the main thread.
 * ER-05, ER-06: the number of logged errors, the error report and deleting the log.
 */
@HiltViewModel
class AboutViewModel @Inject constructor(
    source: AboutSource,
    private val log: ErrorLog,
    private val device: ReportDevice,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ViewModel() {
    private val fixed = flow {
        emit(
            AboutState(
                loading = false,
                versionName = source.versionName(),
                licenseText = source.licenseText(),
                libraries = source.libraries().sortedBy { it.name.lowercase() },
            ),
        )
    }.flowOn(Dispatchers.Default)

    val state: StateFlow<AboutState> = combine(fixed, log.content) { about, content -> about.copy(errorCount = content.errors.size) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AboutState())

    private val _report = MutableStateFlow<String?>(null)
    val report: StateFlow<String?> = _report.asStateFlow()

    /** ER-05: the full report, as it will be shared. */
    fun showReport() {
        viewModelScope.launch { _report.value = ErrorReport.text(log.content.first(), device, clock.now(), zones.zone()) }
    }

    fun hideReport() {
        _report.value = null
    }

    /** ER-06: after the confirmation on the screen. */
    fun deleteLog() {
        _report.value = null
        viewModelScope.launch { log.clear() }
    }
}
