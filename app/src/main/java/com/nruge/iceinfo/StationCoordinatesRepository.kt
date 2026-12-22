// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo

import android.util.Log
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Stations-Koordinaten (EVA → lat/lon) über die bahn.de-Ortssuche.
 *
 * Nötig, weil das neue ICE-Portal-Format (`/api1/rs/trip`) keine Koordinaten und keine
 * Distanzen mehr liefert. Ergebnisse werden pro Prozess gecacht; EVAs, die nicht gefunden
 * wurden, werden nicht erneut versucht, Netzwerkfehler dagegen schon.
 */
object StationCoordinatesRepository {

    private const val ORTE_URL = "https://www.bahn.de/web/api/reiseloesung/orte"

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json, contentType = io.ktor.http.ContentType.Any)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 6000
            connectTimeoutMillis = 4000
            socketTimeoutMillis = 6000
        }
        defaultRequest { header("Accept", "application/json") }
    }

    private val cache = mutableMapOf<String, Pair<Double, Double>>()
    private val notFound = mutableSetOf<String>()

    /** Nach Netzwerkfehlern (z.B. Zug-Internet OFFLINE) nicht bei jedem 5-s-Poll neu versuchen. */
    private val retryAfterMs = mutableMapOf<String, Long>()
    private const val RETRY_BACKOFF_MS = 60_000L
    private val mutex = Mutex()

    @Serializable
    private data class Ort(
        val extId: String? = null,
        val name: String = "",
        val lat: Double = 0.0,
        val lon: Double = 0.0,
        val type: String = ""
    )

    /** Liefert die bekannten Koordinaten für die übergebenen Halte (EVA → Name). */
    suspend fun coordinatesFor(stations: Map<String, String>): Map<String, Pair<Double, Double>> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val missing = mutex.withLock {
            stations.filterKeys {
                it.isNotBlank() && it !in cache && it !in notFound &&
                    (retryAfterMs[it] ?: 0L) <= now
            }
        }
        if (missing.isNotEmpty()) {
            coroutineScope {
                missing.map { (eva, name) -> async { eva to lookup(eva, name) } }.awaitAll()
            }.forEach { (eva, result) ->
                mutex.withLock {
                    when (result) {
                        is Lookup.Found -> cache[eva] = result.coords
                        Lookup.NotFound -> notFound += eva
                        Lookup.Failed -> retryAfterMs[eva] = now + RETRY_BACKOFF_MS
                    }
                }
            }
        }
        mutex.withLock { stations.keys.mapNotNull { eva -> cache[eva]?.let { eva to it } }.toMap() }
    }

    private sealed interface Lookup {
        data class Found(val coords: Pair<Double, Double>) : Lookup
        data object NotFound : Lookup
        data object Failed : Lookup
    }

    private suspend fun lookup(eva: String, name: String): Lookup = try {
        val results: List<Ort> = client.get(ORTE_URL) {
            parameter("suchbegriff", name.ifBlank { eva })
            parameter("typ", "ALL")
            parameter("limit", 10)
        }.body()
        val match = results.firstOrNull { it.extId == eva }
        if (match != null && (match.lat != 0.0 || match.lon != 0.0)) {
            Lookup.Found(match.lat to match.lon)
        } else {
            Lookup.NotFound
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("StationCoords", "Lookup $eva ($name) fehlgeschlagen: ${e.message}")
        Lookup.Failed
    }
}
