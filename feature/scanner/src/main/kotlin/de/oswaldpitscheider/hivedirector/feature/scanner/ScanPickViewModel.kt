package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.PickedHive
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.ScanOutcome
import de.oswaldpitscheider.hivedirector.core.model.calculation.ScanResolver
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ScanPickState(
    val notice: ScanNotice? = null,
    /** An unknown label offers its hive, without the question about the colony. */
    val newHive: NewHiveForm? = null,
    /** "No apiary" first, then the apiaries by name. */
    val apiaries: List<Pair<UUID?, String>> = listOf(null to ""),
    /** QR-39: the types to pick, in the order of HT-03. */
    val typeChoices: List<HiveTypeChoice> = emptyList(),
    /** A hive was picked; the scanner returns to the picker. */
    val closed: Boolean = false,
) {
    /** While something is shown, further codes in front of the camera are ignored. */
    val busy: Boolean get() = notice != null || newHive != null || closed
}

/** HM-40: picks a free hive for a colony by scanning its label and hands it to the picker through [PickedHive]. */
@HiltViewModel
class ScanPickViewModel @Inject constructor(
    private val hives: HiveRepository,
    private val colonies: ColonyRepository,
    private val apiaries: ApiaryRepository,
    private val types: OwnHiveTypeRepository,
    private val picked: PickedHive,
    private val log: ErrorLog,
) : ViewModel() {

    private val _state = MutableStateFlow(ScanPickState())
    val state: StateFlow<ScanPickState> = _state.asStateFlow()

    private var newHiveId: UUID? = null

    fun onCode(text: String) {
        if (_state.value.busy) return
        viewModelScope.launch {
            val live = hives.observeAll().first()
            val id = (QrCode.parse(text) as? QrCode.Valid)?.hiveId
            val deleted = if (id != null && hives.isDeleted(id)) setOf(id) else emptySet()
            when (val outcome = ScanResolver.resolve(text, live, deleted, colonies.observeOpenPlacements().first())) {
                is ScanOutcome.OpenHive -> {
                    val retired = live.find { it.meta.id == outcome.hiveId }?.status == HiveStatus.RETIRED
                    if (retired) notice(ScanNotice.HiveRetired) else pick(outcome.hiveId)
                }
                is ScanOutcome.OpenColony -> notice(ScanNotice.HiveOccupied)
                is ScanOutcome.CreateHive -> offer(outcome, text)
                is ScanOutcome.NumberTaken -> notice(ScanNotice.NumberTaken(outcome.number.value, outcome.owner.displayName))
                ScanOutcome.DeletedHive -> notice(ScanNotice.DeletedHive)
                ScanOutcome.NotHiveDirectorCode -> notice(ScanNotice.NotHiveDirectorCode)
            }
        }
    }

    fun updateNewHive(form: NewHiveForm) = _state.update { it.copy(newHive = form) }

    /** HM-40: the hive keeps the number and the UUID of its label and is chosen once saved. */
    fun createHive() {
        val form = _state.value.newHive ?: return
        val id = newHiveId ?: return
        viewModelScope.launch {
            when (val result = hives.create(form.toInput(), id)) {
                is WriteResult.Saved -> {
                    _state.update { it.copy(newHive = null) }
                    pick(id)
                }
                is WriteResult.Rejected -> _state.update { it.copy(newHive = null, notice = ScanNotice.Rejected(result.errors.first())) }
                WriteResult.NotFound -> _state.update { it.copy(newHive = null) }
            }
        }
    }

    /** Closes a notice or the offer of a new hive; scanning goes on. */
    fun dismiss() = _state.update { it.copy(notice = null, newHive = null) }

    private fun pick(hiveId: UUID) {
        // ER-08: what the scan led to, never the code, which holds the hive number.
        log.step(Steps.scanned("PickHive"))
        picked.pick(hiveId)
        _state.update { it.copy(closed = true) }
    }

    private fun notice(notice: ScanNotice) = _state.update { it.copy(notice = notice) }

    private suspend fun offer(outcome: ScanOutcome.CreateHive, text: String) {
        newHiveId = outcome.hiveId
        val options = apiaries.observeAll().first().sortedBy { it.name }.map { it.meta.id to it.name }
        val choices = HiveTypes.choices(types.observeAll().first())
        _state.update {
            it.copy(
                newHive = NewHiveForm(outcome.number.value, occupant = OccupantChoice.NOTHING, type = preselectedType(text, choices)),
                apiaries = listOf<Pair<UUID?, String>>(null to "") + options,
                typeChoices = choices,
            )
        }
    }
}
