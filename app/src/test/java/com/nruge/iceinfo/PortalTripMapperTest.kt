// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo

import com.nruge.iceinfo.model.PortalTrip
import com.nruge.iceinfo.util.mapPortalTrip
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Echte Antwort von `/api1/rs/trip` (ICE 1577, 2026-12-03, kurz vor Wabern). */
class PortalTripMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val trip: PortalTrip = json.decodeFromString(
        javaClass.classLoader!!.getResource("portal_trip_ice1577.json")!!.readText()
    )

    // Kassel-Wilhelmshöhe → Wabern, Zug-GPS dazwischen (aus /status zum selben Zeitpunkt)
    private val trainLat = 51.186309
    private val trainLon = 9.4554938333

    private fun coordsForAll() = trip.stops.associate {
        it.stationEvaNumber to when (it.stationEvaNumber) {
            "8003200" -> 51.313 to 9.447

            // Kassel-Wilhelmshöhe
            "8000368" -> 51.103 to 9.358

            // Wabern
            else -> 50.0 + trip.stops.indexOf(it) * 0.01 to 9.0
        }
    }

    @Test
    fun `stammdaten und halte werden uebernommen`() {
        val info = mapPortalTrip(trip, emptyMap(), trainLat, trainLon)
        assertEquals("ICE", info.trainType)
        assertEquals("1577", info.vzn)
        assertEquals(16, info.stops.size)
        assertEquals("Bremen Hbf", info.stops.first().station?.name)
        assertEquals("8000191", info.stops.last().station?.evaNr)
    }

    @Test
    fun `passed und naechster halt aus actualNextStop`() {
        val stops = mapPortalTrip(trip, emptyMap(), trainLat, trainLon).stops
        assertTrue(stops.take(4).all { it.info!!.passed })
        assertFalse(stops[4].info!!.passed)
        assertEquals("Wabern(Bz Kassel)", stops[4].station?.name)
    }

    @Test
    fun `zeiten werden je nach eventType als ankunft oder abfahrt gesetzt`() {
        val stops = mapPortalTrip(trip, emptyMap(), trainLat, trainLon).stops
        val start = stops[0].timetable!!
        assertEquals(java.time.Instant.parse("2026-12-03T08:15:00Z").toEpochMilli(), start.scheduledDepartureTime)
        assertEquals(java.time.Instant.parse("2026-12-03T08:16:56Z").toEpochMilli(), start.actualDepartureTime)
        assertEquals(0L, start.scheduledArrivalTime)

        val hannover = stops[1].timetable!!
        assertEquals(java.time.Instant.parse("2026-12-03T09:14:00Z").toEpochMilli(), hannover.scheduledArrivalTime)
        assertEquals(java.time.Instant.parse("2026-12-03T09:18:29Z").toEpochMilli(), hannover.actualArrivalTime)
    }

    @Test
    fun `gleis und hinweise werden uebernommen`() {
        val stops = mapPortalTrip(trip, emptyMap(), trainLat, trainLon).stops
        assertEquals("13", stops[8].track?.actual)
        assertEquals("Reparatur an einer Weiche", stops[9].delayReasons?.firstOrNull()?.text)
        assertTrue(stops[0].delayReasons.isNullOrEmpty())
    }

    @Test
    fun `ohne koordinaten bleiben alle distanzen null`() {
        val info = mapPortalTrip(trip, emptyMap(), trainLat, trainLon)
        assertEquals(0, info.actualPosition)
        assertTrue(info.stops.all { it.info!!.distanceFromStart == 0 && it.info!!.distance == 0 })
    }

    @Test
    fun `mit koordinaten wird position zwischen letztem und naechstem halt berechnet`() {
        val info = mapPortalTrip(trip, coordsForAll(), trainLat, trainLon)
        val kassel = info.stops[3].info!!
        val wabern = info.stops[4].info!!
        assertTrue(wabern.distanceFromStart > kassel.distanceFromStart)
        assertTrue(info.actualPosition in kassel.distanceFromStart..wabern.distanceFromStart)
        // Zug ist ~14 km hinter Kassel, Kassel–Wabern ~24 km Luftlinie
        val sinceKassel = info.actualPosition - kassel.distanceFromStart
        assertTrue("sinceKassel=$sinceKassel", sinceKassel in 12_000..16_000)
        assertEquals(wabern.distanceFromStart - info.actualPosition, wabern.distance)
        assertEquals(51.103, info.stops[4].station?.geocoordinates?.latitude ?: 0.0, 1e-9)
    }
}
