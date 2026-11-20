package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.calculation.ScanOutcome
import de.oswaldpitscheider.hivedirector.core.model.calculation.ScanResolver
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveSetup
import de.oswaldpitscheider.hivedirector.core.model.repository.Occupant
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** WA-20: what "Done" shows. */
data class ScanMoveSummary(val moved: Int, val created: Int)

data class ScanMoveState(
    /** WA-20: hives moved to this apiary in this run. */
    val moved: Int = 0,
    /** WA-20: hives set up with a colony from new labels in this run. */
    val created: Int = 0,
    /** Counts every hive moved or created; each new value is confirmed with a short vibration. */
    val confirmations: Int = 0,
    val notice: ScanNotice? = null,
    /** Set by "Done"; closing it leaves the scanner. */
    val summary: ScanMoveSummary? = null,
)

/**
 * WA-20, ADR 0080: at the apiary [apiaryId], every scan takes effect at once. A hive of another apiary or without one
 * moves here from today (WA-12); a label no hive was created for becomes a hive with a new colony here (QR-27).
 */
@HiltViewModel(assistedFactory = ScanMoveViewModel.Factory::class)
class ScanMoveViewModel @AssistedInject constructor(
    @Assisted private val apiaryId: UUID,
    private val hives: HiveRepository,
    private val types: OwnHiveTypeRepository,
    private val setup: HiveSetup,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
    private val log: ErrorLog,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(apiaryId: UUID): ScanMoveViewModel
    }

    private val _state = MutableStateFlow(ScanMoveState())
    val state: StateFlow<ScanMoveState> = _state.asStateFlow()

    /** The hives moved or created in this run; scanned again, they count once and show nothing. */
    private val handled = HashSet<UUID>()

    /** The code of the last notice; the camera keeps seeing it after the notice is closed. */
    private var lastNoticeCode: String? = null

    /** The camera reports the same code many times a second; one scan is handled at a time. */
    private var working = false

    fun onCode(text: String) {
        if (working || _state.value.notice != null || _state.value.summary != null || text == lastNoticeCode) return
        working = true
        viewModelScope.launch {
            try {
                handle(text)
            } finally {
                working = false
            }
        }
    }

    private suspend fun handle(text: String) {
        // QR-42: a container code is not a hive.
        val code = QrCode.parse(text) as? QrCode.Valid ?: return notice(text, ScanNotice.NotHiveDirectorCode)
        if (code.hiveId in handled) return
        val all = hives.observeAll().first()
        val hive = all.find { it.meta.id == code.hiveId }
        when {
            hive == null -> setUp(text, all)
            hive.apiaryId == apiaryId -> notice(text, ScanNotice.AlreadyAtApiary)
            else -> move(text, hive.meta.id)
        }
    }

    private suspend fun move(text: String, hiveId: UUID) {
        val today = clock.now().atZone(zones.zone()).toLocalDate()
        when (val result = hives.migrate(listOf(hiveId), apiaryId, today)) {
            is WriteResult.Saved -> confirm(hiveId, "MoveHive") { it.copy(moved = it.moved + 1) }
            is WriteResult.Rejected -> notice(text, ScanNotice.Rejected(result.errors.first()))
            WriteResult.NotFound -> notice(text, ScanNotice.DeletedHive)
        }
    }

    /** QR-25, QR-27, QR-39: the hive of a new label with the type of the code and a new colony, at this apiary. */
    private suspend fun setUp(text: String, all: List<Hive>) {
        val deleted = (QrCode.parse(text) as QrCode.Valid).hiveId.takeIf { hives.isDeleted(it) }
        when (val outcome = ScanResolver.resolve(text, all, setOfNotNull(deleted), emptyList())) {
            is ScanOutcome.CreateHive -> {
                val choices = HiveTypes.choices(types.observeAll().first())
                val form = NewHiveForm(outcome.number.value, apiaryId = apiaryId, type = preselectedType(text, choices))
                when (val result = setup.create(form.toInput(), outcome.hiveId, Occupant.NewColony)) {
                    is WriteResult.Saved -> confirm(outcome.hiveId, "CreateHive") { it.copy(created = it.created + 1) }
                    is WriteResult.Rejected -> notice(text, ScanNotice.Rejected(result.errors.first()))
                    WriteResult.NotFound -> notice(text, ScanNotice.DeletedHive)
                }
            }
            is ScanOutcome.NumberTaken -> notice(text, ScanNotice.NumberTaken(outcome.number.value, outcome.owner.displayName))
            ScanOutcome.DeletedHive -> notice(text, ScanNotice.DeletedHive)
            else -> notice(text, ScanNotice.NotHiveDirectorCode)
        }
    }

    private fun confirm(hiveId: UUID, step: String, count: (ScanMoveState) -> ScanMoveState) {
        // ER-08: what the scan did, never the code, which holds the hive number.
        log.step(Steps.scanned(step))
        handled += hiveId
        lastNoticeCode = null
        _state.update { count(it).copy(confirmations = it.confirmations + 1) }
    }

    fun dismiss() = _state.update { it.copy(notice = null) }

    /** WA-20: the summary of this run. */
    fun done() = _state.update { it.copy(summary = ScanMoveSummary(it.moved, it.created)) }

    private fun notice(code: String, notice: ScanNotice) {
        lastNoticeCode = code
        _state.update { it.copy(notice = notice) }
    }
}
