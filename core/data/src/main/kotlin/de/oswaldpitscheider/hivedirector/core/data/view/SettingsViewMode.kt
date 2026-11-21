package de.oswaldpitscheider.hivedirector.core.data.view

import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** BU-02, BU-17: the view kept in the settings of this device. */
class SettingsViewMode @Inject constructor(
    private val settings: SettingsRepository,
    private val db: HiveDirectorDatabase,
) : ViewMode {
    /**
     * BU-17: without a stored choice, the records on the device decide once, and that answer is kept. It is stored only while
     * nothing is stored, so a view chosen meanwhile wins, and the flow then shows that choice.
     */
    override val extended: Flow<Boolean> = settings.extendedView
        .map { stored -> stored ?: db.viewDao().hasExtendedRecords().also { settings.initExtendedView(it) } }
        .distinctUntilChanged()

    override suspend fun setExtended(on: Boolean) = settings.setExtendedView(on)
}
