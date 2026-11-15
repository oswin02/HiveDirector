package de.oswaldpitscheider.hivedirector.feature.harvest.book

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.QualityBook
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QualityBookState(
    /** The year choice is open. */
    val choosing: Boolean = false,
    val years: List<Int> = emptyList(),
    val working: Boolean = false,
    /** The finished file, once, for the share dialog. */
    val shareAddress: String? = null,
    val exportFailed: Boolean = false,
    /** The year that has nothing to write down: a message and no file. */
    val emptyYear: Int? = null,
)

/** HQ-11: asks for a year and writes the operation book of that year, to be shared. */
@HiltViewModel
class QualityBookViewModel @Inject internal constructor(
    private val inputs: QualityBookInputs,
    private val exporter: QualityBookExporter,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(QualityBookState())
    val state: StateFlow<QualityBookState> = _state.asStateFlow()

    /** Opens the year choice: the current year first, then the years with records. */
    fun choose() {
        viewModelScope.launch {
            val today = clock.now().atZone(zones.zone()).toLocalDate()
            _state.update { it.copy(choosing = true, years = QualityBook.yearsOffered(inputs.load(), today)) }
        }
    }

    fun dismiss() = _state.update { it.copy(choosing = false) }

    fun export(year: Int) {
        _state.update { it.copy(choosing = false, working = true) }
        viewModelScope.launch {
            val report = QualityBook.of(year, inputs.load())
            if (report.isEmpty) {
                _state.update { it.copy(working = false, emptyYear = year) }
                return@launch
            }
            val address = exporter.export(report)
            _state.update { it.copy(working = false, shareAddress = address, exportFailed = address == null) }
        }
    }

    /** The share dialog was shown, or the message was read. */
    fun shown() = _state.update { it.copy(shareAddress = null, exportFailed = false, emptyYear = null) }
}

