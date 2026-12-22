// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo

import android.util.Log
import com.nruge.iceinfo.model.Departure
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object DepartureBoardRepository {

    // Internes Web-API von bahn.de (gleiches Backend wie die Website, kein API-Key,
    // gleiches Muster wie WagenreihungRepository). Der frühere Fallback v6.db.transport.rest
    // wurde vom Betreiber im Oktober 2026 abgeschaltet und ist entfernt.
    private const val BAHN_URL = "https://www.bahn.de/web/api/reiseloesung/abfahrten"

    /** Bahn-Produkte, die auf der Abfahrtstafel erscheinen (kein Bus/Tram/U-Bahn). */
    private val RAIL_PRODUCTS = setOf("ICE", "EC_IC", "IR", "REGIONAL", "SBAHN")

    private const val MAX_RESULTS = 30

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json, contentType = io.ktor.http.ContentType.Any)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 8000
            connectTimeoutMillis = 4000
            socketTimeoutMillis = 8000
        }
        defaultRequest {
            header("Accept", "application/json")
        }
    }

    // Zeiten von bahn.de kommen als lokale Zeit ohne Offset (Europe/Berlin).
    private val bahnZone = ZoneId.of("Europe/Berlin")

    private val displayFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

    /**
     * Departures at [evaNr] starting at [fromMs] (epoch millis), within [durationMin] minutes.
     */
    suspend fun fetchDepartures(
        evaNr: String,
        fromMs: Long,
        durationMin: Int = 90
    ): List<Departure> = withContext(Dispatchers.IO) {
        if (evaNr.isBlank()) return@withContext emptyList()
        try {
            fetchFromBahnDe(evaNr, fromMs, durationMin)
        } catch (e: Exception) {
            Log.e("DepartureBoard", "fetchDepartures failed: ${e.message}")
            emptyList()
        }
    }

    // ── bahn.de ──────────────────────────────────────────────────────────────

    private suspend fun fetchFromBahnDe(
        evaNr: String,
        fromMs: Long,
        durationMin: Int
    ): List<Departure> {
        val from = Instant.ofEpochMilli(fromMs).atZone(bahnZone)
        val response: BahnBoardResponse = client.get(BAHN_URL) {
            parameter("ortExtId", evaNr)
            // Seit Dez. 2026 Pflicht, sonst HTTP 500. Eine minimale HAFAS-Ortskennung
            // mit nur der EVA-Nummer genügt (Stationsname wird nicht benötigt).
            parameter("ortId", "A=1@L=$evaNr@")
            parameter("datum", from.format(DateTimeFormatter.ISO_LOCAL_DATE))
            parameter("zeit", from.format(DateTimeFormatter.ofPattern("HH:mm:ss")))
        }.body()

        val windowEndMs = fromMs + durationMin * 60_000L
        return response.entries.asSequence()
            .filter { it.verkehrmittel?.produktGattung in RAIL_PRODUCTS }
            .mapNotNull { entry ->
                val plannedMs = entry.zeit?.let { parseBahnTime(it) } ?: return@mapNotNull null
                val actualMs = entry.ezZeit?.let { parseBahnTime(it) }
                val lineName = (entry.verkehrmittel?.mittelText ?: entry.verkehrmittel?.name)
                    ?.trim().orEmpty()
                if (lineName.isEmpty()) return@mapNotNull null
                TimedDeparture(
                    // Fürs Zeitfenster zählt die tatsächliche Abfahrt: ein verspäteter Zug,
                    // der planmäßig vor der Ankunft führe, ist ggf. noch erreichbar.
                    effectiveMs = actualMs ?: plannedMs,
                    departure = Departure(
                        line = lineName,
                        destination = entry.terminus.orEmpty(),
                        scheduledTime = displayFormatter.format(Instant.ofEpochMilli(plannedMs)),
                        delayMinutes = if (actualMs != null) ((actualMs - plannedMs) / 60_000L).toInt() else 0,
                        platform = entry.ezGleis ?: entry.gleis.orEmpty(),
                        platformChanged = !entry.ezGleis.isNullOrEmpty() &&
                            !entry.gleis.isNullOrEmpty() &&
                            entry.ezGleis != entry.gleis,
                        cancelled = entry.meldungen.any {
                            it.text?.contains("fällt aus", ignoreCase = true) == true
                        },
                        plannedMs = plannedMs
                    )
                )
            }
            .filter { it.effectiveMs in fromMs..windowEndMs }
            .sortedBy { it.effectiveMs }
            .take(MAX_RESULTS)
            .map { it.departure }
            .toList()
    }

    private fun parseBahnTime(value: String): Long? = try {
        LocalDateTime.parse(value).atZone(bahnZone).toInstant().toEpochMilli()
    } catch (_: Exception) {
        null
    }

    /** Zwischentyp, damit nach Zeitfenster gefiltert/sortiert werden kann. */
    private data class TimedDeparture(val departure: Departure, val effectiveMs: Long)

    // ── DTOs bahn.de ─────────────────────────────────────────────────────────

    @Serializable
    private data class BahnBoardResponse(
        val entries: List<BahnBoardEntry> = emptyList()
    )

    @Serializable
    private data class BahnBoardEntry(
        val zeit: String? = null,
        val ezZeit: String? = null,
        val gleis: String? = null,
        val ezGleis: String? = null,
        val terminus: String? = null,
        val verkehrmittel: BahnVerkehrsmittel? = null,
        val meldungen: List<BahnMeldung> = emptyList()
    )

    @Serializable
    private data class BahnVerkehrsmittel(
        val name: String? = null,
        val mittelText: String? = null,
        val produktGattung: String? = null
    )

    @Serializable
    private data class BahnMeldung(
        val text: String? = null
    )
}
