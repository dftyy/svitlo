package com.mishuz.svitlo.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

interface AddressRepository {
    val book: Flow<AddressBook>

    suspend fun add(address: Address)

    suspend fun setActive(address: Address)

    suspend fun delete(address: Address)

    suspend fun saveResponse(address: Address, response: String, fetchedAt: Long)

    suspend fun markFailed(address: Address)
}

val Context.addressDataStore: DataStore<Preferences> by preferencesDataStore("addresses")

class AddressStore(private val dataStore: DataStore<Preferences>) : AddressRepository {

    override val book: Flow<AddressBook> = dataStore.data.map(::read)

    override suspend fun add(address: Address) = update { it.add(address) }

    override suspend fun setActive(address: Address) = update { it.setActive(address) }

    override suspend fun delete(address: Address) = update { it.delete(address) }

    override suspend fun saveResponse(address: Address, response: String, fetchedAt: Long) =
        update { it.saveResponse(address, response, fetchedAt) }

    override suspend fun markFailed(address: Address) = update { it.markFailed(address) }

    private suspend fun update(change: (AddressBook) -> AddressBook) {
        dataStore.edit { preferences -> preferences[KEY] = encode(change(read(preferences))) }
    }

    private fun read(preferences: Preferences): AddressBook =
        preferences[KEY]?.let(::decode) ?: AddressBook()

    private fun encode(book: AddressBook): String {
        val entries = JSONArray()
        book.addresses.forEach { saved ->
            entries.put(
                JSONObject()
                    .put("region_id", saved.address.regionId)
                    .put("city", saved.address.city)
                    .put("street", saved.address.street)
                    .put("house", saved.address.house)
                    .putOpt("response", saved.response)
                    .putOpt("fetched_at", saved.fetchedAt)
                    .put("failed", saved.failed),
            )
        }
        return JSONObject()
            .put("addresses", entries)
            .put("active", book.addresses.indexOfFirst { it.address == book.active })
            .toString()
    }

    private fun decode(text: String): AddressBook = try {
        val root = JSONObject(text)
        val entries = root.getJSONArray("addresses")
        val addresses = List(entries.length()) { index ->
            val entry = entries.getJSONObject(index)
            SavedAddress(
                address = Address(
                    regionId = entry.getInt("region_id"),
                    city = entry.getString("city"),
                    street = entry.getString("street"),
                    house = entry.getString("house"),
                ),
                response = if (entry.has("response")) entry.getString("response") else null,
                fetchedAt = if (entry.has("fetched_at")) entry.getLong("fetched_at") else null,
                failed = entry.optBoolean("failed"),
            )
        }
        AddressBook(addresses, addresses.getOrNull(root.getInt("active"))?.address)
    } catch (_: JSONException) {
        AddressBook()
    }

    private companion object {
        val KEY = stringPreferencesKey("book")
    }
}
