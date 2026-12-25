package com.mishuz.svitlo.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface NotificationSettingsRepository {
    val settings: Flow<NotificationSettings>

    suspend fun update(change: (NotificationSettings) -> NotificationSettings)
}

val Context.notificationDataStore: DataStore<Preferences> by preferencesDataStore("notifications")

class NotificationSettingsStore(private val dataStore: DataStore<Preferences>) :
    NotificationSettingsRepository {

    override val settings: Flow<NotificationSettings> = dataStore.data.map(::read)

    override suspend fun update(change: (NotificationSettings) -> NotificationSettings) {
        dataStore.edit { preferences ->
            val settings = change(read(preferences))
            preferences[ENABLED] = settings.enabled
            preferences[LEAD_MINUTES] = settings.leadMinutes
            preferences[POWER_RETURN] = settings.powerReturn
            preferences[QUIET_HOURS] = settings.quietHours
            preferences[QUIET_START] = settings.quietStart
            preferences[QUIET_END] = settings.quietEnd
        }
    }

    /** The keys of the notifications already dealt with. Each starts with the time it is about. */
    suspend fun sent(): Set<String> = dataStore.data.first()[SENT].orEmpty()

    /** Also forgets keys that are too old to come up again. */
    suspend fun markSent(keys: Set<String>, now: Long) {
        dataStore.edit { preferences ->
            val recent = preferences[SENT].orEmpty().filter {
                (it.substringBefore('|').toLongOrNull() ?: 0) > now - KEEP_SENT_MILLIS
            }
            preferences[SENT] = recent.toSet() + keys
        }
    }

    private fun read(preferences: Preferences): NotificationSettings {
        val defaults = NotificationSettings()
        return NotificationSettings(
            enabled = preferences[ENABLED] ?: defaults.enabled,
            leadMinutes = preferences[LEAD_MINUTES] ?: defaults.leadMinutes,
            powerReturn = preferences[POWER_RETURN] ?: defaults.powerReturn,
            quietHours = preferences[QUIET_HOURS] ?: defaults.quietHours,
            quietStart = preferences[QUIET_START] ?: defaults.quietStart,
            quietEnd = preferences[QUIET_END] ?: defaults.quietEnd,
        )
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("enabled")
        val LEAD_MINUTES = intPreferencesKey("lead_minutes")
        val POWER_RETURN = booleanPreferencesKey("power_return")
        val QUIET_HOURS = booleanPreferencesKey("quiet_hours")
        val QUIET_START = intPreferencesKey("quiet_start")
        val QUIET_END = intPreferencesKey("quiet_end")
        val SENT = stringSetPreferencesKey("sent")
        const val KEEP_SENT_MILLIS = 3 * 24 * 60 * 60 * 1000L
    }
}
