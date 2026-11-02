package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ScanSelectState(
    /** How many colonies of the apiary are selected. */
    val selected: Int = 0,
    /** Counts every colony added; each new value is confirmed with a short vibration (WA-08). */
    val confirmations: Int = 0,
    val notice: ScanNotice? = null,
)

/** WA-08: selects the colonies of [apiaryId] by scanning hive after hive; scanning goes on after each one. */
@HiltViewModel(assistedFactory = ScanSelectViewModel.Factory::class)
class ScanSelectViewModel @AssistedInject constructor(
    @Assisted private val apiaryId: UUID,
    private val hives: HiveRepository,
    private val colonies: ColonyRepository,
    private val selection: ColonySelection,
    private val log: ErrorLog,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(apiaryId: UUID): ScanSelectViewModel
    }

    private val _state = MutableStateFlow(ScanSelectState(selected = selection.at(apiaryId).size))
    val state: StateFlow<ScanSelectState> = _state.asStateFlow()

    /** The code of the last notice; the camera keeps seeing it after the notice is closed. */
    private var lastNoticeCode: String? = null

    fun onCode(text: String) {
        if (_state.value.notice != null || text == lastNoticeCode) return
        viewModelScope.launch {
            val code = QrCode.parse(text) as? QrCode.Valid
            if (code == null) return@launch notice(text, ScanNotice.NotHiveDirectorCode)
            val hive = hives.observeAll().first().find { it.meta.id == code.hiveId }
            val colony = colonies.observeOpenPlacements().first().singleOrNull { it.hiveId == code.hiveId }?.colonyId
            if (hive?.apiaryId != apiaryId || colony == null) return@launch notice(text, ScanNotice.NotAtApiary)
            lastNoticeCode = null
            if (selection.add(apiaryId, listOf(colony))) {
                log.step(Steps.scanned("SelectColony"))
                _state.update { it.copy(selected = selection.at(apiaryId).size, confirmations = it.confirmations + 1) }
            }
        }
    }

    fun dismiss() = _state.update { it.copy(notice = null) }

    private fun notice(code: String, notice: ScanNotice) {
        lastNoticeCode = code
        _state.update { it.copy(notice = notice) }
    }
}
