package com.mishuz.svitlo.data

import java.io.IOException

/**
 * Requests the schedule of [address] and saves it. If the request fails, the last saved
 * schedule stays and is marked as out of date. Returns whether the request succeeded.
 */
suspend fun refreshSchedule(
    address: Address,
    repository: AddressRepository,
    api: OutageApi,
    clock: () -> Long = System::currentTimeMillis,
): Boolean = try {
    repository.saveResponse(address, api.searchResponse(address), clock())
    true
} catch (_: IOException) {
    repository.markFailed(address)
    false
}
