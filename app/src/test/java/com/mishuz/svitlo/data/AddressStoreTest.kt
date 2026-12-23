package com.mishuz.svitlo.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AddressStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val first = Address(5, "м. A", "Перша", "1")
    private val second = Address(5, "м. B", "Друга", "2")

    @Test
    fun savesAddressesAndSchedules() = runBlocking {
        val file = File(folder.root, "test.preferences_pb")
        val store = AddressStore(PreferenceDataStoreFactory.create { file })

        store.add(first)
        store.add(second)
        store.setActive(first)
        store.saveResponse(second, """{"queues":[]}""", 42L)

        assertEquals(
            AddressBook(
                addresses = listOf(
                    SavedAddress(first),
                    SavedAddress(second, """{"queues":[]}""", 42L),
                ),
                active = first,
            ),
            store.book.first(),
        )
    }

    @Test
    fun deletingActiveAddressActivatesAnother() {
        val book = AddressBook().add(first).add(second)

        assertEquals(first, book.delete(second).active)
        assertEquals(AddressBook(), book.delete(second).delete(first))
    }

    @Test
    fun addingKnownAddressDoesNotDuplicateIt() {
        val book = AddressBook().add(first).add(second).add(first)

        assertEquals(2, book.addresses.size)
        assertEquals(first, book.active)
    }
}
