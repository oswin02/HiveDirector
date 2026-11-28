package de.oswaldpitscheider.hivedirector.feature.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterYear
import de.oswaldpitscheider.hivedirector.core.model.calculation.TreatmentRegister
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.MedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RegisterState(
    val loading: Boolean = true,
    val year: Int = 0,
    /** LF-26: false in the current year. */
    val canGoNext: Boolean = false,
    val data: RegisterYear = RegisterYear(0, emptyList(), emptyList()),
    /** TR-05: the PDF is being made. */
    val exporting: Boolean = false,
    /** TR-05: the path of the finished PDF, handed to the share sheet once. */
    val exported: String? = null,
    val exportFailed: Boolean = false,
)

/** TR-04: the treatment register of one year, current year first. */
@HiltViewModel
class RegisterViewModel @Inject constructor(
    treatments: TreatmentRepository,
    purchases: MedicinePurchaseRepository,
    attachments: AttachmentRepository,
    colonies: ColonyRepository,
    persons: PersonRepository,
    private val exporter: RegisterExporter,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    private val today = clock.now().atZone(zones.zone()).toLocalDate()
    private val selected = MutableStateFlow(today.year)
    private val export = MutableStateFlow(ExportState())

    // Eagerly: the register stays current while a purchase or treatment is edited on top of it.
    val state: StateFlow<RegisterState> = combine(
        selected,
        treatments.observeAll(),
        purchases.observeAll(),
        attachments.observeReceiptCounts(),
        combine(colonies.observeDisplayNames(), persons.observeAll(), export, ::Triple),
    ) { year, allTreatments, allPurchases, receipts, (colonyNames, people, exportState) ->
        RegisterState(
            loading = false,
            year = year,
            canGoNext = year < today.year,
            data = TreatmentRegister.ofYear(year, allTreatments, allPurchases, receipts, colonyNames, people.associate { it.meta.id to it.name }),
            exporting = exportState.exporting,
            exported = exportState.exported,
            exportFailed = exportState.failed,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RegisterState())

    fun previous() = selected.update { it - 1 }

    fun next() = selected.update { if (it < today.year) it + 1 else it }

    /** TR-05: makes the PDF of the chosen year; the screen shares it when [RegisterState.exported] is set. */
    fun export() {
        if (export.value.exporting) return
        export.value = ExportState(exporting = true)
        viewModelScope.launch {
            val path = exporter.export(state.value.data)
            export.value = if (path == null) ExportState(failed = true) else ExportState(exported = path)
        }
    }

    fun exportShown() {
        export.value = ExportState()
    }

    private data class ExportState(val exporting: Boolean = false, val exported: String? = null, val failed: Boolean = false)
}
