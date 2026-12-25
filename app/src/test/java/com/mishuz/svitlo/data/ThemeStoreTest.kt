package com.mishuz.svitlo.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ThemeStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun followsTheSystemUntilAThemeIsChosen() = runBlocking {
        val file = File(folder.root, "test.preferences_pb")
        val store = ThemeStore(PreferenceDataStoreFactory.create { file })
        assertEquals(ThemeChoice.SYSTEM, store.theme.first())

        store.setTheme(ThemeChoice.DARK)

        assertEquals(ThemeChoice.DARK, store.theme.first())
    }
}
