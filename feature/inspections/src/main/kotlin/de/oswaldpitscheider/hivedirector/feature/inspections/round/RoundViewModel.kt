package de.oswaldpitscheider.hivedirector.feature.inspections.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.RoundSession
import de.oswaldpitscheider.hivedirector.core.model.calculation.Round
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/** A colony in the summary of a round (WA-07); [name] is null for a colony without a display name (LO-08). */
data class RoundColony(val id: UUID, val name: String?)

data class RoundState(
    val loading: Boolean = true,
    val apiaryName: String? = null,
    val current: UUID? = null,
    val currentName: String? = null,
    /** WA-05: e.g. 7 to 24 for "7 of 24". */
    val position: Pair<Int, Int> = 0 to 0,
    val finished: Boolean = false,
    /** WA-07: in the order they were done. */
    val inspected: List<RoundColony> = emptyList(),
    val skipped: List<RoundColony> = emptyList(),
)

/** A round through the colonies of [apiaryId] (WA-05–WA-07); the round itself lives in [RoundSession]. */
@HiltViewModel(assistedFactory = RoundViewModel.Factory::class)
class RoundViewModel @AssistedInject constructor(
    @Assisted private val apiaryId: UUID,
    private val session: RoundSession,
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(apiaryId: UUID): RoundViewModel
    }

    val state: StateFlow<RoundState> =
        combine(session.round, colonies.observeDisplayNames(), apiaries.observe(apiaryId)) { round, names, apiary ->
            if (round == null || round.apiaryId != apiaryId) return@combine RoundState(apiaryName = apiary?.name)
            fun of(id: UUID) = RoundColony(id, names[id])
            RoundState(
                loading = false,
                apiaryName = apiary?.name,
                current = round.current,
                currentName = round.current?.let(names::get),
                position = round.number to round.size,
                finished = round.finished,
                inspected = round.inspected.map(::of),
                skipped = round.skipped.map(::of),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, RoundState())

    init {
        // A round of this apiary that is running already goes on, e.g. after a scan (WA-06).
        if (session.round.value?.apiaryId != apiaryId) {
            viewModelScope.launch {
                val round = Round.start(apiaryId, colonies.observeAll().first(), colonies.observeOpenPlacements().first(), hives.observeAll().first())
                session.start(round)
            }
        }
    }

    /** WA-05: the inspection of the current colony was saved. */
    fun saved() = session.update(Round::saved)

    fun skip() = session.update(Round::skip)

    /** WA-05: back ends the round. */
    fun end() = session.end()
}
