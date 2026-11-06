package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyRemovals
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyTypes
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestRemovalInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** What is set once for the whole run (HV-14). */
data class RemovalSetup(val date: LocalDate, val personId: UUID? = null, val honeyType: String = "")

/** The combs or kg typed for the scanned hive (HV-13). */
data class RemovalEntry(val combs: String = "", val amountKg: String = "")

/** The colony of the hive just scanned, waiting for its amount; [removalId] is set when it changes a removal of this run. */
data class PendingRemoval(val colony: ScanColonyLine, val removalId: UUID? = null, val combWeight: Grams? = null)

/** The colonies with a removal, the notices of the run, and what "Undo all" did (HV-14). */
data class ScanRemovalSummary(
    val saved: List<ScanColonyLine>,
    val notices: List<ScanNotice>,
    val undone: ScanUndone? = null,
) {
    val canUndo: Boolean get() = undone == null && saved.isNotEmpty()
}

data class ScanRemovalState(
    val today: LocalDate,
    val setup: RemovalSetup,
    val setupError: ValidationError? = null,
    val people: List<Person> = emptyList(),
    /** HV-23: the honey types used before. */
    val honeyTypes: List<String> = emptyList(),
    /** The camera is on; before that date, person and honey type are asked. */
    val scanning: Boolean = false,
    val pending: PendingRemoval? = null,
    val entry: RemovalEntry = RemovalEntry(),
    val entryError: ValidationError? = null,
    val lastSaved: ScanColonyLine? = null,
    /** Counts every removal made; each new value is confirmed with a short vibration. */
    val confirmations: Int = 0,
    val notice: ScanNotice? = null,
    val summary: ScanRemovalSummary? = null,
) {
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, setup.personId)
}

/**
 * HV-14: scans hive after hive; for each colony the beekeeper enters the combs or the kg, and the scanner is ready for the
 * next hive. Date, person and honey type are set once.
 */
@HiltViewModel
class ScanRemovalViewModel @Inject constructor(
    private val removals: HarvestRemovalRepository,
    harvest: HarvestRepository,
    private val hives: HiveRepository,
    private val colonies: ColonyRepository,
    private val ownTypes: OwnHiveTypeRepository,
    private val typeSettings: HiveTypeSettingRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    private val clock: Clock,
    zones: TimeZoneProvider,
    private val log: ErrorLog,
) : ViewModel() {

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(ScanRemovalState(today = today, setup = RemovalSetup(today)))
    val state: StateFlow<ScanRemovalState> = _state.asStateFlow()

    /** The last code handled and when the camera last saw it; as long as it stays in front of the camera it counts once. */
    private var lastCode: String? = null
    private var lastSeen: Instant = Instant.MIN

    /** A removal made in this run, as it was last saved. */
    private class Recorded(val colonyId: UUID, val version: Int)

    /** The removals of this run, for changing them, for the summary and for "Undo all". */
    private val recorded = LinkedHashMap<UUID, Recorded>()
    private val notices = mutableListOf<ScanNotice>()

    init {
        viewModelScope.launch { persons.observeAll().collect { people -> _state.update { it.copy(people = people) } } }
        viewModelScope.launch {
            combine(removals.observeAll(), harvest.observeBatches()) { removalList, batches ->
                HoneyTypes.used(removalList.map { it.honeyType }, batches.map { it.honeyType })
            }.collect { types -> _state.update { it.copy(honeyTypes = types) } }
        }
        viewModelScope.launch {
            val me = settings.myPerson.first()
            _state.update { it.copy(setup = it.setup.copy(personId = it.setup.personId ?: me)) }
        }
    }

    fun setSetup(setup: RemovalSetup) = _state.update { it.copy(setup = setup, setupError = null) }

    /** Turns the camera on once the date is valid (HV-11 style: not in the future). */
    fun start() {
        if (_state.value.setup.date.isAfter(today)) {
            _state.update { it.copy(setupError = ValidationError.DATE_IN_FUTURE) }
            return
        }
        _state.update { it.copy(scanning = true, setupError = null) }
    }

    fun setEntry(entry: RemovalEntry) = _state.update { it.copy(entry = entry, entryError = null) }

    /**
     * The colony living in the scanned hive waits for its amount, or a notice says why not. A colony with a removal from
     * this run opens that removal for changing. The camera sees a label many times while it is held in front of it;
     * only after it was out of sight for a moment does it count again.
     */
    fun onCode(text: String) {
        val now = clock.now()
        val inSight = text == lastCode && Duration.between(lastSeen, now) < OUT_OF_SIGHT
        lastSeen = now
        val current = _state.value
        if (!current.scanning || current.pending != null || current.notice != null || current.summary != null || inSight) return
        lastCode = text
        viewModelScope.launch {
            val code = QrCode.parse(text) as? QrCode.Valid ?: return@launch notice(ScanNotice.NotHiveDirectorCode)
            val hiveList = hives.observeAll().first()
            val hive = hiveList.find { it.meta.id == code.hiveId }
                ?: return@launch notice(if (hives.isDeleted(code.hiveId)) ScanNotice.DeletedHive else ScanNotice.UnknownLabel)
            val placements = colonies.observeOpenPlacements().first()
            val colonyId = Placements.currentColony(hive.meta.id, placements) ?: return@launch notice(ScanNotice.HiveWithoutColony)
            val names = colonies.observeDisplayNames().first()
            val own = ownTypes.observeAll().first()
            val changed = typeSettings.observeAll().first()
            val allowed = HoneyRemovals.allowed(colonyId, placements, hiveList, own, changed)
            val weight = HoneyRemovals.combWeight(colonyId, placements, hiveList, own, changed)
            if (!allowed) return@launch notice(ScanNotice.RemovalNotAllowed(names[colonyId]))
            val line = ScanColonyLine(colonyId, names[colonyId])
            val earlier = recorded.entries.firstOrNull { it.value.colonyId == colonyId }?.key
            val removal = earlier?.let { id -> removals.observeAll().first().find { it.meta.id == id } }
            if (removal == null) {
                _state.update { it.copy(pending = PendingRemoval(line, combWeight = weight), entry = RemovalEntry(), entryError = null) }
            } else {
                val entry = RemovalEntry(removal.combs?.toString().orEmpty(), if (removal.amountEntered) removal.amount?.toKilogramsInput().orEmpty() else "")
                _state.update { it.copy(pending = PendingRemoval(line, removal.meta.id, weight), entry = entry, entryError = null) }
            }
        }
    }

    /** Records the removal of the pending colony; a bad entry stays with its message. */
    fun save() {
        val current = _state.value
        val pending = current.pending ?: return
        val colonyId = pending.colony.colonyId
        viewModelScope.launch {
            val weight = pending.combWeight
            val input = HarvestRemovalInput(colonyId, current.setup.date, current.entry.combs, current.entry.amountKg, current.setup.honeyType, current.setup.personId)
            val result = pending.removalId?.let { removals.update(it, input, weight) } ?: removals.create(input, weight)
            when (result) {
                is WriteResult.Saved -> {
                    recorded[result.value.meta.id] = Recorded(colonyId, result.value.meta.version)
                    log.step(Steps.scanned("HoneyRemoval"))
                    _state.update { it.copy(pending = null, lastSaved = pending.colony, confirmations = it.confirmations + 1, entryError = null) }
                }
                is WriteResult.Rejected -> _state.update { it.copy(entryError = result.errors.first()) }
                WriteResult.NotFound -> _state.update { it.copy(pending = null) }
            }
        }
    }

    /** The hive was scanned but no honey was taken from it. */
    fun skip() = _state.update { it.copy(pending = null, entry = RemovalEntry(), entryError = null) }

    fun dismiss() = _state.update { it.copy(notice = null) }

    /** Ends the run and shows the summary. */
    fun finish() {
        viewModelScope.launch {
            val names = colonies.observeDisplayNames().first()
            _state.update {
                it.copy(
                    scanning = false,
                    pending = null,
                    summary = ScanRemovalSummary(recorded.values.map { ScanColonyLine(it.colonyId, names[it.colonyId]) }, notices.toList()),
                )
            }
        }
    }

    /** Deletes the removals of this run, except the ones changed since, which are named. */
    fun undoAll() {
        viewModelScope.launch {
            val names = colonies.observeDisplayNames().first()
            val live = removals.observeAll().first().associateBy { it.meta.id }
            var removed = 0
            val kept = mutableListOf<ScanColonyLine>()
            recorded.forEach { (id, saved) ->
                val removal = live[id] ?: return@forEach
                if (removal.meta.version == saved.version) {
                    removals.delete(id)
                    removed++
                } else {
                    kept += ScanColonyLine(removal.colonyId, names[removal.colonyId])
                }
            }
            _state.update { it.copy(summary = it.summary?.copy(undone = ScanUndone(removed, kept))) }
        }
    }

    private companion object {
        /** A label that was not seen for this long and appears again was held in front of the camera again. */
        val OUT_OF_SIGHT: Duration = Duration.ofMillis(1_500)
    }

    private fun notice(notice: ScanNotice) {
        notices += notice
        _state.update { it.copy(notice = notice) }
    }
}

/** A weight as it is typed again: kg with a point, no trailing zeros. */
private fun Grams.toKilogramsInput(): String = java.math.BigDecimal(value).movePointLeft(3).stripTrailingZeros().toPlainString()
