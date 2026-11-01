package de.oswaldpitscheider.hivedirector.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNoticeCodec
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalTime

/** Device-local settings in DataStore Preferences (ADR 0006). Unreadable values fall back to their defaults. */
class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override val seasonIntervals: Flow<SeasonIntervals> = setting { prefs ->
        prefs[SettingsKeys.SEASON_INTERVALS]?.let(SeasonIntervalsText::parse) ?: SeasonIntervals.DEFAULT
    }

    override suspend fun setSeasonIntervals(value: SeasonIntervals) {
        dataStore.edit { it[SettingsKeys.SEASON_INTERVALS] = SeasonIntervalsText.format(value) }
    }

    override val reminderTime: Flow<LocalTime> = setting { prefs ->
        prefs[SettingsKeys.REMINDER_TIME]?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: DEFAULT_REMINDER_TIME
    }

    override suspend fun setReminderTime(value: LocalTime) {
        dataStore.edit { it[SettingsKeys.REMINDER_TIME] = value.toString() }
    }

    override val labelPage: Flow<LabelPage> = setting { prefs ->
        prefs[SettingsKeys.LABEL_PAGE]?.let(LabelPageText::parse) ?: LabelPage.DEFAULT
    }

    override suspend fun setLabelPage(value: LabelPage) {
        dataStore.edit { it[SettingsKeys.LABEL_PAGE] = LabelPageText.format(value) }
    }

    override val syncFolder: Flow<String?> = setting { it[SettingsKeys.SYNC_FOLDER] }

    override suspend fun setSyncFolder(uri: String?) {
        dataStore.edit { prefs ->
            if (uri == null) prefs.remove(SettingsKeys.SYNC_FOLDER) else prefs[SettingsKeys.SYNC_FOLDER] = uri
        }
    }

    override val lastSuccessfulSync: Flow<Instant?> = setting { prefs ->
        prefs[SettingsKeys.LAST_SUCCESSFUL_SYNC]?.let(Instant::ofEpochMilli)
    }

    override suspend fun setLastSuccessfulSync(at: Instant) {
        dataStore.edit { it[SettingsKeys.LAST_SUCCESSFUL_SYNC] = at.toEpochMilli() }
    }

    override val syncNotices: Flow<SyncNotices> = setting { prefs ->
        prefs[SettingsKeys.SYNC_NOTICES]?.let(SyncNoticeCodec::decode) ?: SyncNotices.NONE
    }

    override suspend fun setSyncNotices(value: SyncNotices) {
        dataStore.edit { it[SettingsKeys.SYNC_NOTICES] = SyncNoticeCodec.encode(value) }
    }

    private fun <T> setting(read: (Preferences) -> T): Flow<T> = dataStore.data.map(read).distinctUntilChanged()

    companion object {
        /** RM-31. */
        val DEFAULT_REMINDER_TIME: LocalTime = LocalTime.of(8, 0)
    }
}
