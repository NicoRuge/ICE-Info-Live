// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo

import android.util.Log
import com.nruge.iceinfo.util.BridgeArea
import com.nruge.iceinfo.util.RailNetwork
import com.nruge.iceinfo.util.RailPoint
import com.nruge.iceinfo.util.RailStation
import com.nruge.iceinfo.util.RailWay
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlin.math.cos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object OsmRepository {

    private const val OVERPASS_URL = "https://overpass-api.de/api/interpreter"
    private const val HALF_BOX_KM = 14.0

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(json, contentType = ContentType.Any) }
        install(HttpTimeout) {
            requestTimeoutMillis = 25_000
            connectTimeoutMillis = 5_000
            socketTimeoutMillis = 25_000
        }
    }

    /**
     * Lädt das Streckennetz (ohne Neben-/Abstellgleise) samt Geometrie rund um [center].
     * Die Auswertung pro Zugposition läuft danach lokal im TrackLocator.
     *
     * @return null, wenn die Abfrage fehlschlägt
     */
    suspend fun fetchNetwork(center: RailPoint): RailNetwork? = withContext(Dispatchers.IO) {
        val dLat = HALF_BOX_KM / 111.2
        val dLon = dLat / cos(Math.toRadians(center.lat))
        val bbox = "${center.lat - dLat},${center.lon - dLon},${center.lat + dLat},${center.lon + dLon}"
        val query = """
            [out:json][timeout:20][bbox:$bbox];
            way["railway"="rail"]["usage"~"^(main|branch)$"][!"service"]->.w;
            .w out body geom qt;
            rel(bw.w)["route"~"^(tracks|railway)$"]["ref"]["name"];
            out tags qt;
            way["man_made"="bridge"]["name"];
            out tags geom qt;
            node["railway"~"^(station|halt)$"]["name"]["station"!~"^(subway|light_rail)$"];
            out body qt;
        """.trimIndent()
        try {
            val response: OverpassResponse = client.get(OVERPASS_URL) {
                parameter("data", query)
            }.body()
            // Overpass meldet Timeouts mit HTTP 200 und unvollständigen Daten
            response.remark?.let {
                Log.e("OsmRepository", "fetchNetwork incomplete: $it")
                return@withContext null
            }
            response.toNetwork(center)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("OsmRepository", "fetchNetwork failed: ${e::class.simpleName} — ${e.message}")
            null
        }
    }

    private fun OverpassResponse.toNetwork(center: RailPoint): RailNetwork {
        val ways = mutableListOf<RailWay>()
        val stations = mutableListOf<RailStation>()
        val bridgeAreas = mutableListOf<BridgeArea>()
        val routeNames = mutableMapOf<String, String>()
        elements.forEach { element ->
            val tags = element.tags
            val name = tags["name"].orEmpty()
            val points = element.geometry.map { RailPoint(it.lat, it.lon) }
            when {
                element.type == "way" && tags["railway"] == "rail" ->
                    ways += RailWay(element.id, element.nodes, points, tags)

                element.type == "way" -> bridgeAreas += BridgeArea(name, points)

                element.type == "relation" -> {
                    // route=tracks beschreibt die Infrastruktur und hat Vorrang vor route=railway
                    val ref = tags["ref"].orEmpty()
                    if (tags["route"] == "tracks") routeNames[ref] = name else routeNames.getOrPut(ref) { name }
                }

                element.lat != null && element.lon != null ->
                    stations += RailStation(name, RailPoint(element.lat, element.lon), tags["railway"] == "halt")
            }
        }
        return RailNetwork(center, ways, stations, bridgeAreas, routeNames)
    }

    @Serializable
    private data class OverpassResponse(
        val elements: List<OverpassElement> = emptyList(),
        val remark: String? = null
    )

    @Serializable
    private data class OverpassElement(
        val type: String = "",
        val id: Long = 0L,
        val lat: Double? = null,
        val lon: Double? = null,
        val nodes: List<Long> = emptyList(),
        val geometry: List<LatLon> = emptyList(),
        val tags: Map<String, String> = emptyMap()
    )

    @Serializable
    private data class LatLon(val lat: Double = 0.0, val lon: Double = 0.0)
}
