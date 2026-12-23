package com.mishuz.svitlo.ui

import com.mishuz.svitlo.data.Address
import com.mishuz.svitlo.data.AddressBook
import com.mishuz.svitlo.data.AddressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeAddressRepository(initial: AddressBook = AddressBook()) : AddressRepository {

    override val book = MutableStateFlow(initial)

    override suspend fun add(address: Address) = book.update { it.add(address) }

    override suspend fun setActive(address: Address) = book.update { it.setActive(address) }

    override suspend fun delete(address: Address) = book.update { it.delete(address) }

    override suspend fun saveResponse(address: Address, response: String, fetchedAt: Long) =
        book.update { it.saveResponse(address, response, fetchedAt) }

    override suspend fun markFailed(address: Address) = book.update { it.markFailed(address) }
}
