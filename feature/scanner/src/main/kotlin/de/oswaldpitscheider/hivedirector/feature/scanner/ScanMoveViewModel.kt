package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ScanMoveState(
    /** WA-20: the hives scanned so far, each once. */
    val count: Int = 0,
    /** Counts every hive added; each new value is confirmed with a short vibration. */
    val confirmations: Int = 0,
    val notice: ScanNotice? = null,
)

/** What "Done" leads to (WA-20). */
sealed interface ScanMoveDone {
    /** The migration of [hiveIds] to [apiaryId]; nothing moves before it is saved. */
    data class Migrate(val apiaryId: UUID, val hiveIds: List<UUID>) : ScanMoveDone

    data object Close : ScanMoveDone
}

/**
 * WA-20, ADR 0063: at the apiary [apiaryId], collects the hives of other apiaries by scanning hive after hive. The
 * scanning changes nothing; "Done" hands the hives to the migration.
 */
@HiltViewModel(assistedFactory = ScanMoveViewModel.Factory::class)
class ScanMoveViewModel @AssistedInject constructor(
    @Assisted private val apiaryId: UUID,
    private val hives: HiveRepository,
    private val log: ErrorLog,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(apiaryId: UUID): ScanMoveViewModel
    }

    private val _state = MutableStateFlow(ScanMoveState())
    val state: StateFlow<ScanMoveState> = _state.asStateFlow()

    /** In the order they were scanned. */
    private val collected = LinkedHashSet<UUID>()

    /** The code of the last notice; the camera keeps seeing it after the notice is closed. */
    private var lastNoticeCode: String? = null

    fun onCode(text: String) {
        if (_state.value.notice != null || text == lastNoticeCode) return
        viewModelScope.launch {
            val code = QrCode.parse(text) as? QrCode.Valid ?: return@launch notice(text, ScanNotice.NotHiveDirectorCode)
            val hive = hives.observeAll().first().find { it.meta.id == code.hiveId }
                ?: return@launch notice(text, if (hives.isDeleted(code.hiveId)) ScanNotice.DeletedHive else ScanNotice.UnknownLabel)
            if (hive.apiaryId == apiaryId) return@launch notice(text, ScanNotice.AlreadyAtApiary)
            lastNoticeCode = null
            if (collected.add(hive.meta.id)) {
                log.step(Steps.scanned("MoveHive"))
                _state.update { it.copy(count = collected.size, confirmations = it.confirmations + 1) }
            }
        }
    }

    fun dismiss() = _state.update { it.copy(notice = null) }

    fun done(): ScanMoveDone = if (collected.isEmpty()) ScanMoveDone.Close else ScanMoveDone.Migrate(apiaryId, collected.toList())

    private fun notice(code: String, notice: ScanNotice) {
        lastNoticeCode = code
        _state.update { it.copy(notice = notice) }
    }
}
