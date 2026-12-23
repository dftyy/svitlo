package com.mishuz.svitlo.data

/** A saved address with the last schedule response received for it. */
data class SavedAddress(
    val address: Address,
    val response: String? = null,
    val fetchedAt: Long? = null,
    /** Whether the latest request for this address failed. */
    val failed: Boolean = false,
)

/** The saved addresses. One of them is active whenever the list is not empty. */
data class AddressBook(
    val addresses: List<SavedAddress> = emptyList(),
    val active: Address? = null,
) {
    val activeEntry: SavedAddress?
        get() = addresses.firstOrNull { it.address == active }

    /** Saves [address], if it is new, and makes it active. */
    fun add(address: Address): AddressBook {
        val known = addresses.any { it.address == address }
        return AddressBook(
            addresses = if (known) addresses else addresses + SavedAddress(address),
            active = address,
        )
    }

    fun setActive(address: Address): AddressBook =
        if (addresses.any { it.address == address }) copy(active = address) else this

    /** If the active address is deleted, the first remaining one becomes active. */
    fun delete(address: Address): AddressBook {
        val remaining = addresses.filterNot { it.address == address }
        return AddressBook(
            addresses = remaining,
            active = if (active == address) remaining.firstOrNull()?.address else active,
        )
    }

    fun saveResponse(address: Address, response: String, fetchedAt: Long): AddressBook =
        copy(
            addresses = addresses.map {
                if (it.address == address) it.copy(response = response, fetchedAt = fetchedAt, failed = false) else it
            },
        )

    fun markFailed(address: Address): AddressBook =
        copy(addresses = addresses.map { if (it.address == address) it.copy(failed = true) else it })
}
