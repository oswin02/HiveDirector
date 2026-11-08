package de.oswaldpitscheider.hivedirector.feature.hives.migrate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveStays
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** What is migrated: a whole apiary, the hives of selected colonies (WA-12), or single hives (WA-13). */
sealed interface MigrateSource {
    data class Apiary(val id: UUID) : MigrateSource

    data class Colonies(val ids: List<UUID>) : MigrateSource

    data class Hives(val ids: List<UUID>) : MigrateSource
}

/** Where the hives go: an existing apiary, or a new one named on the screen. */
sealed interface MigrateTarget {
    data class Existing(val id: UUID) : MigrateTarget

    data object New : MigrateTarget
}

/** Fields that can show an error message. */
enum class MigrateField { NAME, DATE }

/** The summary after saving: how many hives moved and where to. */
data class MigrateResult(val hives: Int, val apiaryName: String)

data class MigrateState(
    /** The day of the migration; today by default, not in the future (WA-12). */
    val date: LocalDate,
    /** The last day that can be picked. */
    val today: LocalDate = date,
    val loading: Boolean = true,
    val hiveCount: Int = 0,
    /** The apiary that is migrated as a whole; null for a selection or single hives. */
    val fromName: String? = null,
    /** The apiaries to pick, by name; the way back first (WA-15). The apiary all hives stand at is left out. */
    val targets: List<Pair<MigrateTarget, String>> = emptyList(),
    /** WA-15: the apiary all hives came from on one day. */
    val backTo: UUID? = null,
    val target: MigrateTarget? = null,
    val newName: String = "",
    val errors: Map<MigrateField, ValidationError> = emptyMap(),
    val result: MigrateResult? = null,
) {
    val canSave: Boolean get() = hiveCount > 0 && target != null && result == null
}

/**
 * Moves hives with their colonies to another apiary on a date (WA-12, WA-13, WA-15). [presetTarget] is the apiary
 * chosen already, e.g. the one the hives were scanned at (WA-20); null offers the way back first.
 */
@HiltViewModel(assistedFactory = MigrateViewModel.Factory::class)
class MigrateViewModel @AssistedInject constructor(
    @Assisted private val source: MigrateSource,
    @Assisted private val presetTarget: UUID?,
    private val hives: HiveRepository,
    private val apiaries: ApiaryRepository,
    private val colonies: ColonyRepository,
    private val selection: ColonySelection,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(source: MigrateSource, presetTarget: UUID?): MigrateViewModel
    }

    private val _state = MutableStateFlow(MigrateState(date = clock.now().atZone(zones.zone()).toLocalDate()))
    val state: StateFlow<MigrateState> = _state.asStateFlow()

    /** The hives chosen when the screen opened; they stay the same while it is open. */
    private var hiveIds: List<UUID> = emptyList()

    init {
        viewModelScope.launch {
            val hiveList = hives.observeAll().first()
            hiveIds = when (source) {
                is MigrateSource.Apiary -> hiveList.filter { it.apiaryId == source.id }.map { it.meta.id }
                is MigrateSource.Hives -> source.ids.filter { id -> hiveList.any { it.meta.id == id } }
                is MigrateSource.Colonies -> {
                    val open = colonies.observeOpenPlacements().first()
                    source.ids.mapNotNull { Placements.currentHive(it, open) }.distinct()
                }
            }
            val apiaryList = apiaries.observeAll().first()
            val backTo = HiveStays.backTo(hiveIds, hives.observeAllStays().first())?.takeIf { id -> apiaryList.any { it.meta.id == id } }
            // Every hive standing at one apiary: going there would change nothing.
            val standing = hiveList.filter { it.meta.id in hiveIds }.map { it.apiaryId }.distinct().singleOrNull()
            val targets = apiaryList
                .filter { it.meta.id != standing }
                .sortedByDescending { it.meta.id == backTo }
                .map { MigrateTarget.Existing(it.meta.id) to it.name }
            _state.update { state ->
                state.copy(
                    loading = false,
                    hiveCount = hiveIds.size,
                    fromName = (source as? MigrateSource.Apiary)?.let { from -> apiaryList.find { it.meta.id == from.id }?.name },
                    targets = targets,
                    backTo = backTo,
                    target = (presetTarget?.takeIf { id -> targets.any { it.first == MigrateTarget.Existing(id) } } ?: backTo)?.let(MigrateTarget::Existing),
                )
            }
        }
    }

    fun selectTarget(target: MigrateTarget) = _state.update { it.copy(target = target, errors = it.errors - MigrateField.NAME) }

    fun setNewName(name: String) = _state.update { it.copy(newName = name, errors = it.errors - MigrateField.NAME) }

    fun setDate(date: LocalDate) = _state.update { it.copy(date = date, errors = it.errors - MigrateField.DATE) }

    fun save() {
        val state = _state.value
        val target = state.target ?: return
        if (!state.canSave) return
        viewModelScope.launch {
            // Checked before a new apiary is created, so a rejected date leaves no apiary behind.
            val stays = hives.observeAllStays().first()
            val check = HiveStays.migrate(hiveIds, (target as? MigrateTarget.Existing)?.id ?: UUID.randomUUID(), state.date, state.today, stays)
            if (check is HiveStays.Migration.Rejected) return@launch reject(MigrateField.DATE, check.error)
            val moving = (check as HiveStays.Migration.Planned).started.size
            val (apiaryId, apiaryName) = when (target) {
                is MigrateTarget.Existing -> target.id to state.targets.first { it.first == target }.second
                MigrateTarget.New -> when (val created = apiaries.create(ApiaryInput(name = state.newName))) {
                    is WriteResult.Saved -> created.value.meta.id to created.value.name
                    is WriteResult.Rejected -> return@launch reject(MigrateField.NAME, created.errors.first())
                    WriteResult.NotFound -> return@launch
                }
            }
            when (val result = hives.migrate(hiveIds, apiaryId, state.date)) {
                is WriteResult.Saved -> {
                    // The selected colonies stand at another apiary now.
                    if (source is MigrateSource.Colonies) selection.clear()
                    _state.update { it.copy(errors = emptyMap(), result = MigrateResult(moving, apiaryName)) }
                }
                is WriteResult.Rejected -> reject(MigrateField.DATE, result.errors.first())
                WriteResult.NotFound -> Unit
            }
        }
    }

    private fun reject(field: MigrateField, error: ValidationError) = _state.update { it.copy(errors = mapOf(field to error)) }
}
