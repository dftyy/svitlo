package com.mishuz.svitlo.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The theme of the app. [SYSTEM] follows the setting of the phone. */
enum class ThemeChoice { LIGHT, DARK, SYSTEM }

interface ThemeRepository {
    val theme: Flow<ThemeChoice>

    suspend fun setTheme(theme: ThemeChoice)
}

val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore("appearance")

class ThemeStore(private val dataStore: DataStore<Preferences>) : ThemeRepository {

    override val theme: Flow<ThemeChoice> = dataStore.data.map { preferences ->
        ThemeChoice.entries.firstOrNull { it.name == preferences[THEME] } ?: ThemeChoice.SYSTEM
    }

    override suspend fun setTheme(theme: ThemeChoice) {
        dataStore.edit { it[THEME] = theme.name }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
    }
}
