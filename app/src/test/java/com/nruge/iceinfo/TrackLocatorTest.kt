// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo

import com.nruge.iceinfo.model.RailFeatureType
import com.nruge.iceinfo.util.BridgeArea
import com.nruge.iceinfo.util.RailNetwork
import com.nruge.iceinfo.util.RailPoint
import com.nruge.iceinfo.util.RailStation
import com.nruge.iceinfo.util.RailWay
import com.nruge.iceinfo.util.TrackLocator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackLocatorTest {

    /** Punkt in Metern relativ zu einem Ursprung bei 52° N, 10° O. */
    private fun p(east: Double, north: Double): RailPoint {
        val origin = RailPoint(52.0, 10.0)
        return TrackLocator.offset(TrackLocator.offset(origin, 0.0, north), Math.PI / 2, east)
    }

    private fun way(id: Long, nodes: List<Long>, points: List<RailPoint>, vararg tags: Pair<String, String>) = RailWay(id, nodes, points, mapOf("railway" to "rail", *tags))

    // Strecke 1733 nach Norden: frei – Tunnel (2 Abschnitte) – frei – Brücke – frei
    private val main = listOf(
        way(1, listOf(1, 2), listOf(p(0.0, 0.0), p(0.0, 2000.0)), "ref" to "1733", "maxspeed" to "280"),
        way(
            2,
            listOf(2, 3),
            listOf(p(0.0, 2000.0), p(0.0, 3000.0)),
            "ref" to "1733",
            "maxspeed" to "250",
            "tunnel" to "yes",
            "tunnel:name" to "Testtunnel",
            "name" to "SFS Nord–Süd"
        ),
        // entgegen der Fahrtrichtung digitalisiert
        way(3, listOf(4, 3), listOf(p(0.0, 3500.0), p(0.0, 3000.0)), "ref" to "1733", "tunnel" to "yes"),
        way(4, listOf(4, 5), listOf(p(0.0, 3500.0), p(0.0, 5000.0)), "ref" to "1733"),
        way(5, listOf(5, 6), listOf(p(0.0, 5000.0), p(0.0, 5400.0)), "ref" to "1733", "bridge" to "viaduct"),
        way(6, listOf(6, 7), listOf(p(0.0, 5400.0), p(0.0, 9000.0)), "ref" to "1733")
    )
    private val secondTrack =
        way(10, listOf(20, 21), listOf(p(4.5, 0.0), p(4.5, 9000.0)), "ref" to "1733", "maxspeed" to "280")
    private val oldLine =
        way(11, listOf(30, 31), listOf(p(-40.0, 0.0), p(-40.0, 9000.0)), "ref" to "1732", "maxspeed" to "160")

    // Zweigt bei Knoten 4 fast geradeaus ab, führt einen Tunnel, der nicht auf der eigenen Strecke liegt
    private val branch =
        way(
            12,
            listOf(4, 40),
            listOf(p(0.0, 3500.0), p(150.0, 6000.0)),
            "ref" to "9999",
            "tunnel" to "yes",
            "tunnel:name" to "Falscher Tunnel"
        )

    private val network = RailNetwork(
        center = p(0.0, 0.0),
        ways = main + secondTrack + oldLine + branch,
        stations = listOf(
            RailStation("Voraus", p(60.0, 7000.0), isHalt = false),
            RailStation("Dahinter", p(0.0, 200.0), isHalt = false),
            RailStation("Abseits", p(3000.0, 4000.0), isHalt = true)
        ),
        bridgeAreas = listOf(
            BridgeArea("Testbrücke", listOf(p(-10.0, 4990.0), p(10.0, 4990.0), p(10.0, 5410.0), p(-10.0, 5410.0)))
        ),
        routeNames = mapOf("1733" to "SFS Hannover–Würzburg", "1732" to "Altstrecke")
    )

    private fun locatorMoving(from: RailPoint, to: RailPoint) = TrackLocator().apply {
        updatePosition(from.lat, from.lon)
        updatePosition(to.lat, to.lon)
    }

    private fun TrackLocator.at(point: RailPoint, speed: Int = 200) = locate(network, point.lat, point.lon, speed)

    @Test
    fun `strecke, tempo und gleiszahl werden erkannt`() {
        val pos = p(1.0, 1000.0)
        val info = locatorMoving(p(1.0, 600.0), pos).at(pos)!!.trackInfo
        assertEquals("SFS Hannover–Würzburg", info.routeName)
        assertEquals("1733", info.routeNumber)
        assertEquals(280, info.maxSpeed)
        assertEquals(2, info.tracks)
    }

    @Test
    fun `features liegen voraus auf der eigenen strecke mit entfernung und laenge`() {
        val pos = p(0.0, 1000.0)
        val data = locatorMoving(p(0.0, 600.0), pos).at(pos)!!
        assertNull(data.currentStructure)
        assertEquals(listOf("Testtunnel", "Testbrücke", "Voraus"), data.features.map { it.name })
        assertEquals(1.0, data.features[0].distanceKm, 0.01)
        assertEquals(1500.0, data.features[0].lengthM!!.toDouble(), 5.0)
        assertEquals(4.0, data.features[1].distanceKm, 0.01)
        assertEquals(400.0, data.features[1].lengthM!!.toDouble(), 5.0)
        assertEquals(6.0, data.features[2].distanceKm, 0.01)
    }

    @Test
    fun `gegenrichtung dreht die vorausschau um`() {
        val pos = p(0.0, 4000.0)
        val data = locatorMoving(p(0.0, 4400.0), pos).at(pos)!!
        assertEquals(listOf("Testtunnel", "Dahinter"), data.features.map { it.name })
        assertEquals(0.5, data.features[0].distanceKm, 0.01)
    }

    @Test
    fun `aktueller tunnel mit gesamtlaenge auch im unbenannten abschnitt`() {
        val pos = p(0.0, 3200.0)
        val current = locatorMoving(p(0.0, 2800.0), pos).at(pos)!!.currentStructure!!
        assertEquals(RailFeatureType.TUNNEL, current.type)
        assertEquals("Testtunnel", current.name)
        assertEquals(1500.0, current.lengthM!!.toDouble(), 5.0)
    }

    @Test
    fun `aktuelle bruecke bekommt namen aus dem brueckenumriss`() {
        val pos = p(0.0, 5200.0)
        val current = locatorMoving(p(0.0, 4900.0), pos).at(pos)!!.currentStructure!!
        assertEquals(RailFeatureType.BRIDGE, current.type)
        assertEquals("Testbrücke", current.name)
    }

    @Test
    fun `hohes tempo schliesst parallele altstrecke aus`() {
        val pos = p(-25.0, 1000.0) // GPS näher an der Altstrecke
        assertEquals("1732", locatorMoving(p(-25.0, 700.0), pos).at(pos, speed = 120)!!.trackInfo.routeNumber)
        assertEquals("1733", locatorMoving(p(-25.0, 700.0), pos).at(pos, speed = 250)!!.trackInfo.routeNumber)
    }

    @Test
    fun `ohne fahrtrichtung keine vorausschau aber streckeninfo`() {
        val pos = p(0.0, 1000.0)
        val data = TrackLocator().apply { updatePosition(pos.lat, pos.lon) }.at(pos, speed = 0)!!
        assertEquals("1733", data.trackInfo.routeNumber)
        assertTrue(data.features.isEmpty())
    }

    @Test
    fun `fern vom gleis kein treffer`() {
        val pos = p(800.0, 1000.0)
        assertNull(locatorMoving(p(800.0, 600.0), pos).at(pos))
    }
}
