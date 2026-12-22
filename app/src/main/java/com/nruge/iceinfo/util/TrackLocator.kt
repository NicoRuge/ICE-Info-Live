// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.util

import com.nruge.iceinfo.model.OsmTrackData
import com.nruge.iceinfo.model.RailFeature
import com.nruge.iceinfo.model.RailFeatureType
import com.nruge.iceinfo.model.TrackInfo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private const val METERS_PER_DEGREE = 111_195.0

data class RailPoint(val lat: Double, val lon: Double)

/** Ein OSM-Gleisabschnitt. [nodeIds] und [points] laufen parallel. */
class RailWay(
    val id: Long,
    val nodeIds: List<Long>,
    val points: List<RailPoint>,
    val tags: Map<String, String>
) {
    val ref: String? = tags["ref"]?.takeIf { it.isNotBlank() }
    val maxSpeed: Int? =
        listOf("maxspeed", "maxspeed:forward", "maxspeed:backward").firstNotNullOfOrNull { tags[it]?.toIntOrNull() }
    val structure: RailFeatureType? = when {
        tags["tunnel"].let { it != null && it !in NOT_A_TUNNEL } -> RailFeatureType.TUNNEL
        tags["bridge"].let { it != null && it != "no" } -> RailFeatureType.BRIDGE
        else -> null
    }

    private companion object {
        val NOT_A_TUNNEL = setOf("no", "culvert", "building_passage")
    }
}

class RailStation(val name: String, val point: RailPoint, val isHalt: Boolean)

/** Benannter Brücken-Umriss (`man_made=bridge`) — trägt oft den Namen, der am Gleis fehlt. */
class BridgeArea(val name: String, val outline: List<RailPoint>)

/** Gleisnetz eines Kartenausschnitts; einmal geladen, danach lokal ausgewertet. */
class RailNetwork(
    val center: RailPoint,
    ways: List<RailWay>,
    val stations: List<RailStation> = emptyList(),
    bridgeAreas: List<BridgeArea> = emptyList(),
    /** Streckennummer (VzG) → Streckenname aus den OSM-Relationen. */
    private val routeNames: Map<String, String> = emptyMap()
) {
    val ways: List<RailWay> = ways.filter { it.points.size >= 2 && it.points.size == it.nodeIds.size }

    internal val waysByNode: Map<Long, List<RailWay>> =
        HashMap<Long, MutableList<RailWay>>().also { map ->
            this.ways.forEach { way -> way.nodeIds.distinct().forEach { map.getOrPut(it) { mutableListOf() } += way } }
        }

    private val structureNames: Map<Long, String> = buildMap {
        this@RailNetwork.ways.forEach { way ->
            val type = way.structure ?: return@forEach
            val key = if (type == RailFeatureType.TUNNEL) "tunnel:name" else "bridge:name"
            val name = way.tags[key]
                // "name" am Gleis ist meist der Streckenname → nur nutzen, wenn es nach Bauwerk klingt
                ?: way.tags["name"]?.takeIf { STRUCTURE_NAME.containsMatchIn(it) }
                ?: if (type == RailFeatureType.BRIDGE) {
                    val i = (way.points.size - 1) / 2
                    val mid = RailPoint(
                        (way.points[i].lat + way.points[i + 1].lat) / 2,
                        (way.points[i].lon + way.points[i + 1].lon) / 2
                    )
                    bridgeAreas.firstOrNull { it.contains(mid) }?.name
                } else {
                    null
                }
            if (!name.isNullOrBlank()) put(way.id, name)
        }
    }

    internal fun structureName(way: RailWay): String? = structureNames[way.id]

    internal fun routeName(way: RailWay): String? = way.ref?.let { ref -> ref.split(';').firstNotNullOfOrNull { routeNames[it.trim()] } }
        ?: way.tags["name"]?.takeIf { it.isNotBlank() && !STRUCTURE_NAME.containsMatchIn(it) }

    private fun BridgeArea.contains(p: RailPoint): Boolean {
        var inside = false
        var j = outline.lastIndex
        for (i in outline.indices) {
            val a = outline[i]
            val b = outline[j]
            if ((a.lat > p.lat) != (b.lat > p.lat) &&
                p.lon < (b.lon - a.lon) * (p.lat - a.lat) / (b.lat - a.lat) + a.lon
            ) {
                inside = !inside
            }
            j = i
        }
        return inside
    }

    private companion object {
        val STRUCTURE_NAME = Regex("tunnel|brücke|viadukt|überführung", RegexOption.IGNORE_CASE)
    }
}

/**
 * Ordnet die Zugposition dem befahrenen Gleis zu (Map-Matching) und folgt ihm in
 * Fahrtrichtung. Merkt sich Fahrtrichtung und zuletzt befahrene Strecke, damit die
 * Zuordnung bei parallelen Strecken nicht springt. Nicht thread-safe.
 */
class TrackLocator {
    private var lastFix: RailPoint? = null
    private var lastWayId: Long? = null
    private var lastRef: String? = null

    /** Fahrtrichtung in Radiant (0 = Nord, im Uhrzeigersinn); null, solange der Zug nicht gefahren ist. */
    var heading: Double? = null
        private set

    fun reset() {
        lastFix = null
        lastWayId = null
        lastRef = null
        heading = null
    }

    /** Bei jeder neuen Position aufrufen — auch, wenn noch kein Netz geladen ist. */
    fun updatePosition(lat: Double, lon: Double) {
        val fix = RailPoint(lat, lon)
        val previous = lastFix
        if (previous == null) {
            lastFix = fix
            return
        }
        val moved = distanceM(previous, fix)
        if (moved < MIN_MOVE_M) return // Stillstand/GPS-Rauschen: Richtung behalten
        // Nach langer Lücke (App war im Hintergrund) sagt die Luftlinie nichts über die Richtung aus
        heading = if (moved > MAX_MOVE_M) null else bearing(previous, fix)
        lastFix = fix
    }

    /** @return null, wenn kein Gleis nah genug an der Position liegt. */
    fun locate(network: RailNetwork, lat: Double, lon: Double, speedKmh: Int): OsmTrackData? {
        val match = match(network, RailPoint(lat, lon), speedKmh) ?: return null
        val way = match.way
        lastWayId = way.id
        lastRef = way.ref

        val direction = heading?.let { h ->
            val segment = bearing(way.points[match.segment], way.points[match.segment + 1])
            if (angleDiff(segment, h) <= PI / 2) 1 else -1
        }
        val ahead = walk(network, match, direction ?: 1)
        val behind = walk(network, match, -(direction ?: 1))

        return OsmTrackData(
            trackInfo = TrackInfo(
                routeName = network.routeName(way),
                routeNumber = way.ref,
                maxSpeed = way.maxSpeed,
                electrified = way.tags["electrified"],
                voltage = way.tags["voltage"]?.toIntOrNull(),
                tracks = countTracks(network, match),
                usage = way.tags["usage"]
            ),
            currentStructure = currentStructure(network, ahead, behind),
            // Ohne bekannte Fahrtrichtung wäre "voraus" geraten
            features = if (direction != null) featuresAhead(network, ahead) else emptyList()
        )
    }

    private class Match(val way: RailWay, val segment: Int, val point: RailPoint)

    private fun match(network: RailNetwork, pos: RailPoint, speedKmh: Int): Match? {
        var best: Match? = null
        var bestScore = Double.MAX_VALUE
        for (way in network.ways) {
            for (i in 0 until way.points.lastIndex) {
                val a = way.points[i]
                val b = way.points[i + 1]
                val (point, _) = project(pos, a, b)
                val distance = distanceM(pos, point)
                if (distance > MAX_MATCH_M) continue
                var score = distance
                heading?.let { h ->
                    val diff = angleDiff(bearing(a, b), h)
                    if (minOf(diff, PI - diff) > MAX_HEADING_DIFF) score += 80
                }
                // Mit 250 km/h fährt der Zug nicht auf der parallelen 160er-Altstrecke
                way.maxSpeed?.let { if (speedKmh > it + SPEED_TOLERANCE_KMH) score += 60 }
                if (way.id == lastWayId) score -= 5
                if (way.ref != null && way.ref == lastRef) score -= 10
                if (score < bestScore) {
                    bestScore = score
                    best = Match(way, i, point)
                }
            }
        }
        return best
    }

    /** Parallele Gleise derselben Strecke: Schnittpunkte mit der Senkrechten zum Gleis zählen. */
    private fun countTracks(network: RailNetwork, match: Match): Int {
        val origin = match.point
        val course = bearing(match.way.points[match.segment], match.way.points[match.segment + 1])
        val ux = sin(course)
        val uy = cos(course)
        val offsets = mutableListOf(0.0)
        for (way in network.ways) {
            if (way.ref != match.way.ref) continue
            for (i in 0 until way.points.lastIndex) {
                val (ax, ay) = toLocal(origin, way.points[i])
                val (bx, by) = toLocal(origin, way.points[i + 1])
                val alongA = ax * ux + ay * uy
                val alongB = bx * ux + by * uy
                if ((alongA > 0) == (alongB > 0)) continue
                val t = alongA / (alongA - alongB)
                val offset = (ax + t * (bx - ax)) * uy - (ay + t * (by - ay)) * ux
                if (abs(offset) <= PARALLEL_TRACK_M && offsets.none { abs(it - offset) < 2.0 }) offsets += offset
            }
        }
        return offsets.size
    }

    private class Run(val way: RailWay, val startM: Double, val endM: Double)
    private class Walk(val runs: List<Run>, val points: List<Pair<RailPoint, Double>>)

    /** Folgt dem Gleis über Abschnittsgrenzen hinweg; an Verzweigungen geradeaus und auf derselben Strecke. */
    private fun walk(network: RailNetwork, start: Match, startDirection: Int): Walk {
        var way = start.way
        var direction = startDirection
        var index = if (direction > 0) start.segment + 1 else start.segment
        var current = start.point
        var travelled = 0.0
        val visited = hashSetOf(way.id)
        val runs = mutableListOf<Run>()
        val points = mutableListOf(current to 0.0)

        while (true) {
            val runStart = travelled
            var before = current
            while (index in way.points.indices) {
                val next = way.points[index]
                if (next != current) {
                    travelled += distanceM(current, next)
                    before = current
                    current = next
                    points += current to travelled
                }
                index += direction
            }
            runs += Run(way, runStart, travelled)
            if (travelled > LOOKAHEAD_M) break

            val node = way.nodeIds[index - direction]
            // Beginnt der Zug exakt am Abschnittsende, gibt es noch kein durchfahrenes Segment
            val course = if (before != current) {
                bearing(before, current)
            } else {
                val inner = way.points[index - 2 * direction]
                bearing(inner, current)
            }
            var bestScore = MAX_TURN
            var next: Triple<RailWay, Int, Int>? = null
            for (candidate in network.waysByNode[node].orEmpty()) {
                if (candidate.id in visited) continue
                val at = candidate.nodeIds.indexOf(node)
                for (d in intArrayOf(1, -1)) {
                    val to = candidate.points.getOrNull(at + d) ?: continue
                    val turn = angleDiff(course, bearing(candidate.points[at], to))
                    if (turn >= MAX_TURN) continue
                    val score = turn - if (candidate.ref == way.ref) MAX_TURN else 0.0
                    if (score < bestScore) {
                        bestScore = score
                        next = Triple(candidate, at + d, d)
                    }
                }
            }
            val (nextWay, nextIndex, nextDirection) = next ?: break
            way = nextWay
            index = nextIndex
            direction = nextDirection
            visited += way.id
        }
        return Walk(runs, points)
    }

    private class Structure(
        val type: RailFeatureType,
        val name: String?,
        val startM: Double,
        val endM: Double,
        /** false, wenn das Bauwerk am Rand der geladenen Daten abgeschnitten ist. */
        val complete: Boolean
    )

    /** Fasst aufeinanderfolgende Abschnitte desselben Bauwerks zusammen. */
    private fun structures(network: RailNetwork, walk: Walk): List<Structure> {
        val result = mutableListOf<Structure>()
        walk.runs.forEachIndexed { i, run ->
            val type = run.way.structure ?: return@forEachIndexed
            val name = network.structureName(run.way)
            val complete = i < walk.runs.lastIndex
            val previous = result.lastOrNull()
            if (previous != null && previous.endM == run.startM && previous.type == type &&
                (previous.name == name || previous.name == null || name == null)
            ) {
                result[result.lastIndex] = Structure(type, previous.name ?: name, previous.startM, run.endM, complete)
            } else {
                result += Structure(type, name, run.startM, run.endM, complete)
            }
        }
        return result
    }

    private fun currentStructure(network: RailNetwork, ahead: Walk, behind: Walk): RailFeature? {
        val front = structures(network, ahead).firstOrNull()?.takeIf { it.startM == 0.0 } ?: return null
        // Beide Richtungen starten im selben Abschnitt, also im selben Bauwerk
        val back = structures(network, behind).firstOrNull()?.takeIf { it.startM == 0.0 } ?: return null
        return RailFeature(
            name = front.name ?: back.name,
            type = front.type,
            distanceKm = 0.0,
            lengthM = (front.endM + back.endM).roundToInt().takeIf { front.complete && back.complete }
        )
    }

    private fun featuresAhead(network: RailNetwork, ahead: Walk): List<RailFeature> {
        val structures = structures(network, ahead)
            .filter { it.startM > 0.0 }
            // Namenlose Kurzbrücken (Straßenunterführungen etc.) wären nur Rauschen
            .filter { it.type == RailFeatureType.TUNNEL || it.name != null || it.endM - it.startM >= MIN_UNNAMED_BRIDGE_M }
            .map {
                RailFeature(
                    name = it.name,
                    type = it.type,
                    distanceKm = it.startM / 1000,
                    lengthM = (it.endM - it.startM).roundToInt().takeIf { _ -> it.complete }
                )
            }
        val stations = network.stations.mapNotNull { station ->
            val along = distanceAlong(ahead, station.point) ?: return@mapNotNull null
            RailFeature(
                name = station.name,
                type = if (station.isHalt) RailFeatureType.HALT else RailFeatureType.STATION,
                distanceKm = along / 1000
            )
        }.sortedBy { it.distanceKm }.distinctBy { it.name }

        return (structures + stations)
            .filter { it.distanceKm * 1000 <= LOOKAHEAD_M }
            .sortedBy { it.distanceKm }
            .take(MAX_FEATURES)
    }

    /** Entfernung entlang des Gleises bis zum Bahnhof; null, wenn er nicht an der Strecke oder schon hinter uns liegt. */
    private fun distanceAlong(walk: Walk, target: RailPoint): Double? {
        var bestDistance = MAX_STATION_OFFSET_M
        var along: Double? = null
        for (i in 0 until walk.points.lastIndex) {
            val (a, startM) = walk.points[i]
            val (b, endM) = walk.points[i + 1]
            val (point, t) = project(target, a, b)
            val distance = distanceM(target, point)
            if (distance < bestDistance) {
                bestDistance = distance
                along = startM + t * (endM - startM)
            }
        }
        return along?.takeIf { it > 0.0 }
    }

    companion object {
        private const val MIN_MOVE_M = 40.0
        private const val MAX_MOVE_M = 2_000.0
        private const val MAX_MATCH_M = 120.0
        private const val MAX_HEADING_DIFF = 35 * PI / 180
        private const val SPEED_TOLERANCE_KMH = 15
        private const val PARALLEL_TRACK_M = 25.0
        private const val MAX_TURN = 40 * PI / 180
        private const val LOOKAHEAD_M = 20_000.0
        private const val MIN_UNNAMED_BRIDGE_M = 100.0
        private const val MAX_STATION_OFFSET_M = 250.0
        private const val MAX_FEATURES = 10

        fun distanceM(a: RailPoint, b: RailPoint): Double {
            val (x, y) = toLocal(a, b)
            return hypot(x, y)
        }

        /** Punkt in [meters] Entfernung Richtung [bearing] (Radiant). */
        fun offset(from: RailPoint, bearing: Double, meters: Double) = RailPoint(
            from.lat + meters * cos(bearing) / METERS_PER_DEGREE,
            from.lon + meters * sin(bearing) / (METERS_PER_DEGREE * cos(from.lat * PI / 180))
        )

        /** Lokale Ebene in Metern (x = Ost, y = Nord) — bei Entfernungen bis ~20 km genau genug. */
        private fun toLocal(origin: RailPoint, p: RailPoint): Pair<Double, Double> = Pair(
            (p.lon - origin.lon) * METERS_PER_DEGREE * cos(origin.lat * PI / 180),
            (p.lat - origin.lat) * METERS_PER_DEGREE
        )

        private fun bearing(a: RailPoint, b: RailPoint): Double {
            val (x, y) = toLocal(a, b)
            return atan2(x, y)
        }

        /** Winkel zwischen zwei Richtungen, 0..π. */
        private fun angleDiff(a: Double, b: Double): Double {
            val diff = abs(a - b) % (2 * PI)
            return if (diff > PI) 2 * PI - diff else diff
        }

        /** Nächster Punkt auf der Strecke a–b und sein Anteil 0..1. */
        private fun project(p: RailPoint, a: RailPoint, b: RailPoint): Pair<RailPoint, Double> {
            val (ax, ay) = toLocal(p, a)
            val (bx, by) = toLocal(p, b)
            val dx = bx - ax
            val dy = by - ay
            val lengthSq = dx * dx + dy * dy
            val t = if (lengthSq == 0.0) 0.0 else (-(ax * dx + ay * dy) / lengthSq).coerceIn(0.0, 1.0)
            return RailPoint(a.lat + t * (b.lat - a.lat), a.lon + t * (b.lon - a.lon)) to t
        }
    }
}
