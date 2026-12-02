package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.ContainerScan
import de.oswaldpitscheider.hivedirector.core.model.calculation.ContainerScans
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.calculation.ScanOutcome
import de.oswaldpitscheider.hivedirector.core.model.calculation.ScanResolver
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveSetup
import de.oswaldpitscheider.hivedirector.core.model.repository.Occupant
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** Where a scan leads; `:app` maps it to the screens of other features. */
sealed interface ScanNavigation {
    /** [printedNumber] is the number on the label when it differs from the stored one (QR-23). */
    data class Colony(val colonyId: UUID, val printedNumber: String?) : ScanNavigation

    /** QR-45: the batch that is in the scanned container. */
    data class Batch(val batchId: UUID) : ScanNavigation

    /** QR-45: the scanned container is free; a batch is started in it. */
    data class NewBatch(val containerId: UUID) : ScanNavigation

    data class Hive(val hiveId: UUID, val printedNumber: String?) : ScanNavigation
}

/** A scan that leads nowhere; the scanner keeps running once it is dismissed (QR-24, QR-25). */
sealed interface ScanNotice {
    data object NotHiveDirectorCode : ScanNotice

    /** WA-20: the scanned hive stands at the apiary the hives are moved to. */
    data object AlreadyAtApiary : ScanNotice

    data object DeletedHive : ScanNotice

    /** [owner] is the display name of the hive that has the [number] already. */
    data class NumberTaken(val number: String, val owner: String) : ScanNotice

    data class Rejected(val error: ValidationError) : ScanNotice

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

    /** QR-47: the container of the label was deleted. */
    data object DeletedContainer : ScanNotice

    /** QR-45: while picking a container for a batch, one that holds a batch. */
    data object ContainerInUse : ScanNotice

    /** TP-21: while scanning with a template, a colony that has its record from this batch already. */
    /** HV-14: the colony lives in a hive of a type that forbids honey removals; [colony] is its display name. */
    data class RemovalNotAllowed(val colony: String?) : ScanNotice

    data class AlreadyRecorded(val colony: String?) : ScanNotice
}

/** QR-47: the container offered for a label no container was created for; the name can be changed. */
data class NewContainerForm(val name: String, val error: ValidationError? = null)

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
    val newContainer: NewContainerForm? = null,
    /** "No apiary" first, then the apiaries by name. */
    val apiaries: List<Pair<UUID?, String>> = listOf(null to ""),
    /** QR-25: active colonies without a hive, with their display name (null without a name). */
    val freeColonies: List<Pair<UUID, String?>> = emptyList(),
    /** QR-39: the types to pick, in the order of HT-03. */
    val typeChoices: List<HiveTypeChoice> = emptyList(),
) {
    /** While something is shown, further codes in front of the camera are ignored. */
    val busy: Boolean get() = navigation != null || notice != null || newHive != null || newContainer != null
}

/** Handles scanned codes (QR-22–QR-25, QR-27, IN-08, IN-09, ADR 0015, ADR 0024, ADR 0040). */
@HiltViewModel(assistedFactory = ScanViewModel.Factory::class)
class ScanViewModel @AssistedInject constructor(
    /** QR-57: the apiary whose colony list opened the scanner. */
    @Assisted private val atApiary: UUID?,
    private val hives: HiveRepository,
    private val colonies: ColonyRepository,
    private val apiaries: ApiaryRepository,
    private val types: OwnHiveTypeRepository,
    private val setup: HiveSetup,
    private val containers: HarvestContainerRepository,
    private val harvest: HarvestRepository,
    private val log: ErrorLog,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(atApiary: UUID?): ScanViewModel
    }

    private val _state = MutableStateFlow(ScanState())
    val state: StateFlow<ScanState> = _state.asStateFlow()

    private var newHiveId: UUID? = null
    private var newContainerId: UUID? = null

    fun onCode(text: String) {
        if (_state.value.busy) return
        // Block further codes at once; the camera reports the same code many times a second.
        _state.update { it.copy(notice = null) }
        viewModelScope.launch {
            // QR-42: a container code has the kind c; every other text goes on as a hive code.
            val container = QrCode.parse(text) as? QrCode.ContainerCode
            if (container != null) return@launch handleContainer(text, container.containerId)
            val outcome = ScanResolver.resolve(text, hives.observeAll().first(), hives.deletedHiveOf(text), colonies.observeOpenPlacements().first())
            // ER-08: what the scan led to, never the code, which holds the hive number.
            log.step(Steps.scanned(stepName(outcome)))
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

    /** QR-45, QR-47: the batch in the container, a new batch in a free one, the offer to create it, or a notice. */
    private suspend fun handleContainer(text: String, containerId: UUID) {
        val deleted = if (containers.isDeleted(containerId)) setOf(containerId) else emptySet()
        val outcome = ContainerScans.resolve(text, containers.observeAll().first(), harvest.observeBatches().first(), deleted)
        log.step(Steps.scanned(stepName(outcome)))
        when (outcome) {
            is ContainerScan.Holds -> navigate(ScanNavigation.Batch(outcome.batchId))
            is ContainerScan.Free -> navigate(ScanNavigation.NewBatch(outcome.container.meta.id))
            is ContainerScan.Unknown -> {
                newContainerId = outcome.containerId
                _state.update { it.copy(newContainer = NewContainerForm(outcome.name)) }
            }
            ContainerScan.Deleted -> notice(ScanNotice.DeletedContainer)
            ContainerScan.NotContainer -> notice(ScanNotice.NotHiveDirectorCode)
        }
    }

    fun updateNewContainer(form: NewContainerForm) = _state.update { it.copy(newContainer = form) }

    /** QR-47: the container keeps the UUID of its label; a batch is started in it. */
    fun createContainer() {
        val form = _state.value.newContainer ?: return
        val id = newContainerId ?: return
        viewModelScope.launch {
            when (val result = containers.create(HarvestContainerInput(form.name), id)) {
                is WriteResult.Saved -> _state.update { it.copy(newContainer = null, navigation = ScanNavigation.NewBatch(id)) }
                is WriteResult.Rejected -> _state.update { it.copy(newContainer = form.copy(error = result.errors.first())) }
                WriteResult.NotFound -> _state.update { it.copy(newContainer = null) }
            }
        }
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
    fun dismiss() = _state.update { it.copy(notice = null, newHive = null, newContainer = null) }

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
                newHive = NewHiveForm(
                    outcome.number.value,
                    // QR-57: only an apiary that still exists.
                    apiaryId = atApiary?.takeIf { id -> options.any { it.first == id } },
                    type = preselectedType(text, choices),
                ),
                apiaries = listOf<Pair<UUID?, String>>(null to "") + options,
                freeColonies = free,
                typeChoices = choices,
            )
        }
    }
}

/** ER-08: the names of the scan results in the trail, written out because R8 renames the classes (ADR 0111). */

private fun stepName(outcome: ScanOutcome): String = when (outcome) {
    is ScanOutcome.OpenColony -> "OpenColony"
    is ScanOutcome.OpenHive -> "OpenHive"
    is ScanOutcome.CreateHive -> "CreateHive"
    is ScanOutcome.NumberTaken -> "NumberTaken"
    ScanOutcome.DeletedHive -> "DeletedHive"
    ScanOutcome.NotHiveDirectorCode -> "NotHiveDirectorCode"
}

private fun stepName(outcome: ContainerScan): String = when (outcome) {
    is ContainerScan.Holds -> "Holds"
    is ContainerScan.Free -> "Free"
    is ContainerScan.Unknown -> "Unknown"
    ContainerScan.Deleted -> "Deleted"
    ContainerScan.NotContainer -> "NotContainer"
}
