// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.util

import com.nruge.iceinfo.model.ApiStop
import com.nruge.iceinfo.model.DelayReason
import com.nruge.iceinfo.model.Geocoordinates
import com.nruge.iceinfo.model.PortalTrip
import com.nruge.iceinfo.model.Station
import com.nruge.iceinfo.model.StopInfo
import com.nruge.iceinfo.model.Timetable
import com.nruge.iceinfo.model.Track
import com.nruge.iceinfo.model.TripInfo
import java.time.Instant
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Übersetzt das neue `/api1/rs/trip`-Format ins alte [TripInfo], damit der Rest der App
 * (Mapping, UI, Aufzeichnung) unverändert bleibt.
 *
 * Das neue Format hat keine Distanzen. Sind für ALLE Halte Koordinaten bekannt ([coords],
 * EVA → lat/lon), werden `distanceFromStart` als kumulierte Luftlinie zwischen den Halten
 * und `actualPosition` aus der Zug-GPS-Position ([trainLat]/[trainLon]) berechnet. Fehlt auch
 * nur eine Koordinate, bleiben alle Distanzen 0 — lieber keine als falsche Kilometer
 * (die würden sonst in Aufzeichnungen und die Stats-API wandern).
 */
fun mapPortalTrip(
    trip: PortalTrip,
    coords: Map<String, Pair<Double, Double>>,
    trainLat: Double,
    trainLon: Double,
    fallbackTrainType: String = "ICE"
): TripInfo {
    val stops = trip.stops
    val nextIdx = trip.actualNextStop.coerceIn(0, stops.size)

    val allCoords = stops.isNotEmpty() && stops.all { coords[it.stationEvaNumber] != null }
    val dfs = IntArray(stops.size)
    if (allCoords) {
        for (i in 1 until stops.size) {
            val (aLat, aLon) = coords.getValue(stops[i - 1].stationEvaNumber)
            val (bLat, bLon) = coords.getValue(stops[i].stationEvaNumber)
            dfs[i] = dfs[i - 1] + haversineMeters(aLat, aLon, bLat, bLon)
        }
    }

    val actualPosition = when {
        !allCoords || nextIdx == 0 -> 0

        nextIdx >= stops.size -> dfs.last()

        else -> {
            val prev = nextIdx - 1
            val (pLat, pLon) = coords.getValue(stops[prev].stationEvaNumber)
            val sinceLast = if (trainLat != 0.0 || trainLon != 0.0) {
                haversineMeters(pLat, pLon, trainLat, trainLon)
            } else {
                0
            }
            (dfs[prev] + sinceLast).coerceIn(dfs[prev], dfs[nextIdx])
        }
    }

    val apiStops = stops.mapIndexed { i, s ->
        val scheduled = parseIsoMs(s.scheduledTime)
        val actual = parseIsoMs(s.actualTime)
        val isDeparture = s.eventType.equals("DEPARTURE", ignoreCase = true)
        val c = coords[s.stationEvaNumber]
        ApiStop(
            station = Station(
                name = s.stationName,
                evaNr = s.stationEvaNumber,
                geocoordinates = c?.let { Geocoordinates(it.first, it.second) }
            ),
            info = StopInfo(
                passed = i < nextIdx,
                distance = if (allCoords) (dfs[i] - actualPosition).coerceAtLeast(0) else 0,
                distanceFromStart = dfs[i],
                status = when {
                    s.cancelled -> 1
                    s.additional -> 2
                    else -> 0
                }
            ),
            timetable = if (isDeparture) {
                Timetable(scheduledDepartureTime = scheduled, actualDepartureTime = actual)
            } else {
                Timetable(scheduledArrivalTime = scheduled, actualArrivalTime = actual)
            },
            track = Track(
                actual = s.actualPlatform.orEmpty(),
                scheduled = s.scheduledPlatform.orEmpty()
            ),
            delayReasons = s.notifications.filter { it.text.isNotBlank() }
                .map { DelayReason(it.text) },
            cancelled = s.cancelled
        )
    }

    val displayType = trip.displayValue.substringBefore(' ', "").trim()
    return TripInfo(
        trainType = displayType.ifBlank { fallbackTrainType.ifBlank { "ICE" } },
        vzn = trip.vzn.ifBlank { trip.displayValue.substringAfter(' ', "").trim() },
        actualPosition = actualPosition,
        stops = apiStops
    )
}

private fun parseIsoMs(value: String?): Long = value?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: 0L

internal fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
    val r = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return (r * 2 * atan2(sqrt(a), sqrt(1 - a))).roundToInt()
}
