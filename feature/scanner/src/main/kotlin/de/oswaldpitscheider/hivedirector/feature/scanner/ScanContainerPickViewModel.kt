package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.PickedContainer
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.ContainerScan
import de.oswaldpitscheider.hivedirector.core.model.calculation.ContainerScans
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ScanContainerPickState(
    val notice: ScanNotice? = null,
    /** QR-47: a label no container was created for offers its container. */
    val newContainer: NewContainerForm? = null,
    /** A container was picked; the scanner returns to the batch form. */
    val closed: Boolean = false,
) {
    /** While something is shown, further codes in front of the camera are ignored. */
    val busy: Boolean get() = notice != null || newContainer != null || closed
}

/** QR-45: picks a free container for a batch by scanning its label and hands it to the form through [PickedContainer]. */
@HiltViewModel
class ScanContainerPickViewModel @Inject constructor(
    private val containers: HarvestContainerRepository,
    private val harvest: HarvestRepository,
    private val picked: PickedContainer,
    private val log: ErrorLog,
) : ViewModel() {

    private val _state = MutableStateFlow(ScanContainerPickState())
    val state: StateFlow<ScanContainerPickState> = _state.asStateFlow()

    private var newContainerId: UUID? = null

    fun onCode(text: String) {
        if (_state.value.busy) return
        val containerId = (QrCode.parse(text) as? QrCode.ContainerCode)?.containerId
        if (containerId == null) return notice(ScanNotice.NotHiveDirectorCode)
        viewModelScope.launch {
            val deleted = if (containers.isDeleted(containerId)) setOf(containerId) else emptySet()
            when (val outcome = ContainerScans.resolve(text, containers.observeAll().first(), harvest.observeBatches().first(), deleted)) {
                is ContainerScan.Free -> pick(outcome.container.meta.id)
                is ContainerScan.Holds -> notice(ScanNotice.ContainerInUse)
                is ContainerScan.Unknown -> {
                    newContainerId = outcome.containerId
                    _state.update { it.copy(newContainer = NewContainerForm(outcome.name)) }
                }
                ContainerScan.Deleted -> notice(ScanNotice.DeletedContainer)
                ContainerScan.NotContainer -> notice(ScanNotice.NotHiveDirectorCode)
            }
        }
    }

    fun updateNewContainer(form: NewContainerForm) = _state.update { it.copy(newContainer = form) }

    /** QR-47: the container keeps the UUID of its label and is picked once saved. */
    fun createContainer() {
        val form = _state.value.newContainer ?: return
        val id = newContainerId ?: return
        viewModelScope.launch {
            when (val result = containers.create(HarvestContainerInput(form.name), id)) {
                is WriteResult.Saved -> {
                    _state.update { it.copy(newContainer = null) }
                    pick(id)
                }
                is WriteResult.Rejected -> _state.update { it.copy(newContainer = form.copy(error = result.errors.first())) }
                WriteResult.NotFound -> _state.update { it.copy(newContainer = null) }
            }
        }
    }

    /** Closes a notice or the offer of a new container; scanning goes on. */
    fun dismiss() = _state.update { it.copy(notice = null, newContainer = null) }

    private fun pick(containerId: UUID) {
        log.step(Steps.scanned("PickContainer"))
        picked.pick(containerId)
        _state.update { it.copy(closed = true) }
    }

    private fun notice(notice: ScanNotice) = _state.update { it.copy(notice = notice) }
}
