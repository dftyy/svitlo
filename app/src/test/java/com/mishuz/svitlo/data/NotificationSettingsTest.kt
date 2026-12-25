package com.mishuz.svitlo.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NotificationSettingsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val defaults = NotificationSettings()

    @Test
    fun keepsLeadTimeWithinLimitsAndSteps() {
        assertEquals(5, defaults.withLeadMinutes(0).leadMinutes)
        assertEquals(180, defaults.withLeadMinutes(500).leadMinutes)
        assertEquals(20, defaults.withLeadMinutes(23).leadMinutes)
    }

    @Test
    fun ignoresQuietHoursThatStartWhenTheyEnd() {
        assertEquals(defaults, defaults.withQuietStart(defaults.quietEnd))
        assertEquals(defaults, defaults.withQuietEnd(defaults.quietStart))
        assertEquals(60, defaults.withQuietStart(60).quietStart)
        assertEquals(90, defaults.withQuietEnd(90).quietEnd)
    }

    @Test
    fun savesSettings() = runBlocking {
        val file = File(folder.root, "test.preferences_pb")
        val store = NotificationSettingsStore(PreferenceDataStoreFactory.create { file })
        assertEquals(defaults, store.settings.first())

        val chosen = NotificationSettings(true, 45, true, true, 22 * 60, 6 * 60 + 30)
        store.update { chosen }

        assertEquals(chosen, store.settings.first())
    }

    @Test
    fun remembersSentNotificationsForSomeDays() = runBlocking {
        val file = File(folder.root, "sent.preferences_pb")
        val store = NotificationSettingsStore(PreferenceDataStoreFactory.create { file })
        val day = 24 * 60 * 60 * 1000L

        store.markSent(setOf("$day|OUTAGE|a"), now = day)
        store.markSent(setOf("${5 * day}|OUTAGE|a"), now = 5 * day)

        assertEquals(setOf("${5 * day}|OUTAGE|a"), store.sent())
    }
}
