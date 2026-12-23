package com.mishuz.svitlo.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException

/**
 * Client for the outage site. Every request throws [IOException] when there is no connection
 * or the response cannot be read.
 */
class OutageApi(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val fetch: (url: String) -> String = ::httpGet,
) {

    suspend fun regions(): List<Region> =
        get("regions", emptyList(), OutageParser::parseRegions)

    suspend fun cities(regionId: Int): List<String> =
        get("cities", listOf("region_id" to "$regionId"), OutageParser::parseNames)

    suspend fun streets(regionId: Int, city: String): List<String> =
        get("streets", listOf("region_id" to "$regionId", "city" to city), OutageParser::parseNames)

    suspend fun houses(regionId: Int, city: String, street: String): List<String> =
        get(
            "houses",
            listOf("region_id" to "$regionId", "city" to city, "street" to street),
            OutageParser::parseNames,
        )

    /** The response body, checked to be readable, so that it can be saved for later. */
    suspend fun searchResponse(address: Address): String =
        get(
            "search",
            listOf(
                "type" to "all",
                "region_id" to "${address.regionId}",
                "city" to address.city,
                "street" to address.street,
                "house" to address.house,
            ),
        ) { body -> body.also(OutageParser::parseSearch) }

    private suspend fun <T> get(
        path: String,
        params: List<Pair<String, String>>,
        parse: (String) -> T,
    ): T = withContext(dispatcher) {
        val query = params.joinToString("&") { (name, value) ->
            "$name=${URLEncoder.encode(value, "UTF-8")}"
        }
        val url = "$BASE_URL/api/outages/$path" + if (query.isEmpty()) "" else "?$query"
        val body = fetch(url)
        try {
            parse(body)
        } catch (e: JSONException) {
            throw IOException("Unexpected response from $path", e)
        }
    }

    private companion object {
        const val BASE_URL = "https://energy.uz.gov.ua"
    }
}

private const val TIMEOUT_MILLIS = 15_000

private fun httpGet(url: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        connection.setRequestProperty("Accept", "application/json")
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            throw IOException("HTTP ${connection.responseCode}")
        }
        return connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}
