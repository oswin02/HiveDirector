package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.PremiumAccess
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockController
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.KoerungSample
import de.oswaldpitscheider.hivedirector.core.model.KoerungTrait
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Koerung
import de.oswaldpitscheider.hivedirector.core.model.calculation.KoerungCheck
import de.oswaldpitscheider.hivedirector.core.model.calculation.KoerungShare
import de.oswaldpitscheider.hivedirector.core.model.repository.KoerungRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.KoerungResultInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseMilli
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields of a Körung result as typed (KO-01, KO-02): the means with up to two decimals, the counts per class. */
data class KoerungForm(
    val date: LocalDate? = null,
    val kind: KoerungKind = KoerungKind.FULL,
    val workers: String = "",
    val drones: String = "",
    val cubital: String = "",
    val hantel: String = "",
    val discoidal: String = "",
    val counts: Map<KoerungCount, String> = emptyMap(),
)

enum class KoerungField { DATE, SAMPLE, MEANS, COUNTS }

/** KO-07: [counted] individuals of a trait against the [sample] typed for it, or null without one. */
data class KoerungCounted(val counted: Int, val sample: Int?)

data class KoerungState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: KoerungForm = KoerungForm(),
    val today: LocalDate,
    /** KO-04: the shares of the traits that have counts, while the counts are typed. */
    val shares: Map<KoerungTrait, List<KoerungShare>> = emptyMap(),
    /** KO-03: the limited classes of those traits, checked. */
    val checks: List<KoerungCheck> = emptyList(),
    /** KO-03: null without a checked trait. */
    val withinLimits: Boolean? = null,
    /** KO-07: how many individuals of each trait with counts are counted. */
    val counted: Map<KoerungTrait, KoerungCounted> = emptyMap(),
    /** KO-07: the classes outside their limits, in the order of the form. */
    val outside: List<KoerungCount> = emptyList(),
    /** QN-17: false when the gate is closed: the papers stay in view, none can be added or removed. */
    val breedingOpen: Boolean = true,
    val errors: Map<KoerungField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
)

/** KO-01 to KO-04: records a Körung result of [queenId], or changes or deletes the result [id]. */
@HiltViewModel(assistedFactory = KoerungEditViewModel.Factory::class)
class KoerungEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("queenId") private val queenId: UUID?,
    private val results: KoerungRepository,
    adder: AttachmentAdder,
    attachments: AttachmentRepository,
    files: AttachmentFiles,
    sync: SyncService,
    captured: CapturedPhotos,
    premium: PremiumAccess,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: UUID?, @Assisted("queenId") queenId: UUID?): KoerungEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(KoerungState(isNew = id == null, loading = id != null, form = KoerungForm(date = today), today = today))
    val state: StateFlow<KoerungState> = _state.asStateFlow()

    /** KO-05: the papers of the Körstelle; for a new result they are kept until it is saved. */
    val papers = AttachmentBlockController(
        AttachmentKind.KOERUNG_PAPER, Attachment.MAX_PAPERS_PER_KOERUNG, viewModelScope, adder, files, sync, captured,
    ) { attachments.observePapers(it) }

    private var closeAfterHint = false

    init {
        papers.owner(id)
        viewModelScope.launch { premium.open.collect { open -> _state.update { it.copy(breedingOpen = open) } } }
        if (id != null) {
            viewModelScope.launch {
                val result = results.observe(id).first()
                _state.update {
                    if (result == null) it.copy(loading = false, closed = true) else withChecks(it.copy(loading = false, form = result.toForm()))
                }
            }
        }
    }

    fun update(form: KoerungForm) = _state.update { withChecks(it.copy(form = form)) }

    fun save() {
        val form = _state.value.form
        val workers = parseWholeNumber(form.workers)
        val drones = parseWholeNumber(form.drones)
        val cubital = hundredths(form.cubital)
        val hantel = hundredths(form.hantel)
        val discoidal = hundredths(form.discoidal)
        val counts = form.counts.mapValues { parseWholeNumber(it.value) }
        val errors = buildMap {
            if (form.date == null) put(KoerungField.DATE, ValidationError.DATE_IN_FUTURE)
            if (listOf(workers, drones).any { it is Validated.Invalid }) put(KoerungField.SAMPLE, ValidationError.NUMBER_INVALID_FORMAT)
            if (listOf(cubital, hantel, discoidal).any { it is Validated.Invalid }) put(KoerungField.MEANS, ValidationError.NUMBER_INVALID_FORMAT)
            if (counts.values.any { it is Validated.Invalid }) put(KoerungField.COUNTS, ValidationError.NUMBER_INVALID_FORMAT)
        }
        if (errors.isNotEmpty()) return _state.update { it.copy(errors = errors) }
        val input = KoerungResultInput(
            queenId = queenId ?: UUID(0, 0),
            date = checkNotNull(form.date),
            kind = form.kind,
            workers = (workers as Validated.Valid).value,
            drones = (drones as Validated.Valid).value,
            cubitalIndexHundredths = (cubital as Validated.Valid).value,
            hantelIndexHundredths = (hantel as Validated.Valid).value,
            discoidalShiftHundredths = (discoidal as Validated.Valid).value,
            counts = counts.mapNotNull { (count, parsed) -> (parsed as Validated.Valid).value?.let { count to it } }.toMap(),
        )
        viewModelScope.launch {
            val result = if (id != null) results.update(id, input) else results.create(input.copy(queenId = checkNotNull(queenId)))
            // KO-05: the papers kept for a new result are attached now that it exists.
            if (result is WriteResult.Saved && id == null) papers.attachPending(result.value.meta.id)
            // AT-07: with the hint to read, the form closes when the hint is dismissed.
            closeAfterHint = papers.state.value.noSyncHint
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> it.copy(errors = emptyMap(), closed = !closeAfterHint)
                    WriteResult.NotFound -> it.copy(closed = true)
                }
            }
        }
    }

    /** AT-07: the hint was read; a result saved with its first paper closes now. */
    fun dismissHint() {
        papers.dismissHint()
        if (closeAfterHint) _state.update { it.copy(closed = true) }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = id != null) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            results.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    /** KO-03, KO-04: the shares and the checks of what is typed so far; a count that is no number counts as none. */
    private fun withChecks(state: KoerungState): KoerungState {
        val counts = state.form.counts.mapNotNull { (count, text) -> (parseWholeNumber(text) as? Validated.Valid)?.value?.let { count to it } }.toMap()
        val shares = KoerungTrait.entries.mapNotNull { trait -> Koerung.shares(counts, trait)?.let { trait to it } }.toMap()
        val checks = Koerung.checks(counts)
        val counted = shares.mapValues { (trait, list) ->
            val typed = when (trait.sample) {
                KoerungSample.WORKERS -> state.form.workers
                KoerungSample.DRONES -> state.form.drones
            }
            KoerungCounted(list.first().counted, (parseWholeNumber(typed) as? Validated.Valid)?.value)
        }
        return state.copy(
            shares = shares, checks = checks, withinLimits = Koerung.withinLimits(counts), counted = counted,
            outside = checks.filter { !it.within }.map { it.count },
        )
    }
}

private fun KoerungResult.toForm() = KoerungForm(
    date = date,
    kind = kind,
    workers = workers?.toString().orEmpty(),
    drones = drones?.toString().orEmpty(),
    cubital = cubitalIndexHundredths?.let(::hundredthsText).orEmpty(),
    hantel = hantelIndexHundredths?.let(::hundredthsText).orEmpty(),
    discoidal = discoidalShiftHundredths?.let(::hundredthsText).orEmpty(),
    counts = counts.mapValues { it.value.toString() },
)

/** A mean as typed: up to two decimals, comma or point; a minus sign for the discoidal shift. Blank is no value. */
private fun hundredths(text: String): Validated<Int?> {
    val trimmed = text.trim()
    val negative = trimmed.startsWith("-")
    return when (val parsed = parseMilli(trimmed.removePrefix("-"), maxDecimals = 2)) {
        is Validated.Invalid -> parsed
        is Validated.Valid -> Validated.Valid(parsed.value?.let { (it / 10) * if (negative) -1 else 1 })
    }
}

/** 235 is "2.35"; trailing zeros stay out ("4.1"). */
internal fun hundredthsText(value: Int): String {
    val sign = if (value < 0) "-" else ""
    val abs = kotlin.math.abs(value)
    val decimals = (abs % 100).toString().padStart(2, '0').trimEnd('0')
    return sign + (abs / 100) + if (decimals.isEmpty()) "" else ".$decimals"
}

private fun Set<ValidationError>.toFieldErrors(): Map<KoerungField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.DATE_IN_FUTURE, ValidationError.QUEEN_NOT_FOUND -> KoerungField.DATE to error
        ValidationError.KOERUNG_SAMPLE_INVALID -> KoerungField.SAMPLE to error
        ValidationError.KOERUNG_MEAN_OUT_OF_RANGE -> KoerungField.MEANS to error
        ValidationError.KOERUNG_COUNT_NEGATIVE, ValidationError.KOERUNG_COUNTS_EXCEED_SAMPLE -> KoerungField.COUNTS to error
        else -> null
    }
}.toMap()
