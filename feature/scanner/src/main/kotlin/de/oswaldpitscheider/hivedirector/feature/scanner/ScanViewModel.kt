package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.RoundSession
import de.oswaldpitscheider.hivedirector.core.model.calculation.ScanOutcome
import de.oswaldpitscheider.hivedirector.core.model.calculation.ScanResolver
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveSetup
import de.oswaldpitscheider.hivedirector.core.model.repository.Occupant
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Where a scan leads; `:app` maps it to the screens of other features. */
sealed interface ScanNavigation {
    /** [printedNumber] is the number on the label when it differs from the stored one (QR-23). */
    data class Colony(val colonyId: UUID, val printedNumber: String?) : ScanNavigation

    data class Hive(val hiveId: UUID, val printedNumber: String?) : ScanNavigation

    /** WA-06: the round jumped to the scanned colony; the scanner closes and the round shows it. */
    data object BackToRound : ScanNavigation
}

/** A scan that leads nowhere; the scanner keeps running once it is dismissed (QR-24, QR-25). */
sealed interface ScanNotice {
    data object NotHiveDirectorCode : ScanNotice

    data object DeletedHive : ScanNotice

    /** [owner] is the display name of the hive that has the [number] already. */
    data class NumberTaken(val number: String, val owner: String) : ScanNotice

    data class Rejected(val error: ValidationError) : ScanNotice

    /** WA-06: during a round, a hive without a colony of the round's apiary. */
    data object NotInRound : ScanNotice

    /** WA-08: while selecting colonies, a hive without a colony of the apiary. */
    data object NotAtApiary : ScanNotice

    /** HM-40: while picking a hive for a colony, a hive with a colony in it. */
    data object HiveOccupied : ScanNotice

    /** HM-40: while picking a hive for a colony, a retired hive. */
    data object HiveRetired : ScanNotice

    /** TP-21: while scanning with a template, a label no hive was created for yet. */
    data object UnknownLabel : ScanNotice

    /** TP-21: while scanning with a template, a hive without a colony. */
    data object HiveWithoutColony : ScanNotice

    /** TP-21: while scanning with a template, a colony that has its record from this batch already. */
    data class AlreadyRecorded(val colony: String?) : ScanNotice
}

/** QR-25: what lives in the hive offered for a new label. */
enum class OccupantChoice { NEW_COLONY, EXISTING, NOTHING }

/** The hive offered for a label printed in advance (QR-25); the number comes from the label. */
data class NewHiveForm(
    val number: String,
    val name: String = "",
    val apiaryId: UUID? = null,
    val occupant: OccupantChoice = OccupantChoice.NEW_COLONY,
    /** The existing colony picked for [OccupantChoice.EXISTING]. */
    val colonyId: UUID? = null,
    /** QR-39: the hive type, preselected from the label. */
    val type: HiveTypeChoice = HiveTypeChoice.None,
) {
    val canCreate: Boolean get() = occupant != OccupantChoice.EXISTING || colonyId != null
}

data class ScanState(
    val navigation: ScanNavigation? = null,
    val notice: ScanNotice? = null,
    val newHive: NewHiveForm? = null,
    /** "No apiary" first, then the apiaries by name. */
    val apiaries: List<Pair<UUID?, String>> = listOf(null to ""),
    /** QR-25: active colonies without a hive, with their display name (null without a name). */
    val freeColonies: List<Pair<UUID, String?>> = emptyList(),
    /** QR-39: the types to pick, in the order of HT-03. */
    val typeChoices: List<HiveTypeChoice> = emptyList(),
) {
    /** While something is shown, further codes in front of the camera are ignored. */
    val busy: Boolean get() = navigation != null || notice != null || newHive != null
}

/** Handles scanned codes (QR-22–QR-25, QR-27, IN-08, IN-09, ADR 0015, ADR 0024, ADR 0040). */
@HiltViewModel
class ScanViewModel @Inject constructor(
    private val hives: HiveRepository,
    private val colonies: ColonyRepository,
    private val apiaries: ApiaryRepository,
    private val types: OwnHiveTypeRepository,
    private val setup: HiveSetup,
    private val round: RoundSession,
    private val log: ErrorLog,
) : ViewModel() {

    private val _state = MutableStateFlow(ScanState())
    val state: StateFlow<ScanState> = _state.asStateFlow()

    private var newHiveId: UUID? = null

    fun onCode(text: String) {
        if (_state.value.busy) return
        // Block further codes at once; the camera reports the same code many times a second.
        _state.update { it.copy(notice = null) }
        viewModelScope.launch {
            val live = hives.observeAll().first()
            val id = (QrCode.parse(text) as? QrCode.Valid)?.hiveId
            val deleted = if (id != null && hives.isDeleted(id)) setOf(id) else emptySet()
            val placements = colonies.observeOpenPlacements().first()
            val outcome = ScanResolver.resolve(text, live, deleted, placements)
            // ER-08: what the scan led to, never the code, which holds the hive number.
            log.step(Steps.scanned(outcome::class.simpleName ?: "unknown"))
            if (round.round.value != null && duringRound(outcome)) return@launch
            when (outcome) {
                is ScanOutcome.OpenColony -> navigate(ScanNavigation.Colony(outcome.colonyId, outcome.printedNumber))
                is ScanOutcome.OpenHive -> navigate(ScanNavigation.Hive(outcome.hiveId, outcome.printedNumber))
                is ScanOutcome.CreateHive -> offer(outcome, text)
                is ScanOutcome.NumberTaken -> notice(ScanNotice.NumberTaken(outcome.number.value, outcome.owner.displayName))
                ScanOutcome.DeletedHive -> notice(ScanNotice.DeletedHive)
                ScanOutcome.NotHiveDirectorCode -> notice(ScanNotice.NotHiveDirectorCode)
            }
        }
    }

    /**
     * WA-06: during a round a colony of its apiary is shown in the round, any other hive gives a notice. Codes that
     * are no HiveDirector code or of a deleted hive keep their own notice. Returns whether the scan was handled.
     */
    private fun duringRound(outcome: ScanOutcome): Boolean {
        if (outcome is ScanOutcome.NotHiveDirectorCode || outcome is ScanOutcome.DeletedHive) return false
        val colonyId = (outcome as? ScanOutcome.OpenColony)?.colonyId
        val jumped = colonyId?.let { id -> round.round.value?.jumpTo(id) }
        if (jumped == null) {
            notice(ScanNotice.NotInRound)
        } else {
            round.update { jumped }
            navigate(ScanNavigation.BackToRound)
        }
        return true
    }

    fun updateNewHive(form: NewHiveForm) = _state.update { it.copy(newHive = form) }

    /**
     * QR-25, QR-27: the hive keeps the number and the UUID of its label; with a colony, the colony opens, ready for
     * the inspection, otherwise the hive.
     */
    fun createHive() {
        val form = _state.value.newHive?.takeIf { it.canCreate } ?: return
        val id = newHiveId ?: return
        val occupant = when (form.occupant) {
            OccupantChoice.NEW_COLONY -> Occupant.NewColony
            OccupantChoice.EXISTING -> Occupant.Existing(checkNotNull(form.colonyId))
            OccupantChoice.NOTHING -> Occupant.None
        }
        viewModelScope.launch {
            val input = form.toInput()
            when (val result = setup.create(input, id, occupant)) {
                is WriteResult.Saved -> {
                    val target = result.value.colonyId?.let { ScanNavigation.Colony(it, printedNumber = null) }
                        ?: ScanNavigation.Hive(id, printedNumber = null)
                    _state.update { it.copy(newHive = null, navigation = target) }
                }
                is WriteResult.Rejected -> _state.update { it.copy(newHive = null, notice = ScanNotice.Rejected(result.errors.first())) }
                WriteResult.NotFound -> _state.update { it.copy(newHive = null) }
            }
        }
    }

    /** Closes a notice or the offer of a new hive; scanning goes on. */
    fun dismiss() = _state.update { it.copy(notice = null, newHive = null) }

    fun navigated() = _state.update { it.copy(navigation = null) }

    private fun navigate(target: ScanNavigation) = _state.update { it.copy(navigation = target) }

    private fun notice(notice: ScanNotice) = _state.update { it.copy(notice = notice) }

    private suspend fun offer(outcome: ScanOutcome.CreateHive, text: String) {
        newHiveId = outcome.hiveId
        val options = apiaries.observeAll().first().sortedBy { it.name }.map { it.meta.id to it.name }
        val placed = colonies.observeOpenPlacements().first().map { it.colonyId }.toSet()
        val names = colonies.observeDisplayNames().first()
        val free = colonies.observeAll().first()
            .filter { it.status == ColonyStatus.ACTIVE && it.meta.id !in placed }
            .map { it.meta.id to names[it.meta.id] }
        val choices = HiveTypes.choices(types.observeAll().first())
        _state.update {
            it.copy(
                newHive = NewHiveForm(outcome.number.value, type = preselectedType(text, choices)),
                apiaries = listOf<Pair<UUID?, String>>(null to "") + options,
                freeColonies = free,
                typeChoices = choices,
            )
        }
    }
}
