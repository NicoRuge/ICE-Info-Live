// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.model

data class TrackInfo(
    /** z.B. "Schnellfahrstrecke Hannover–Würzburg" */
    val routeName: String? = null,
    /** VzG-Streckennummer, z.B. "1733" */
    val routeNumber: String? = null,
    val maxSpeed: Int? = null,
    val electrified: String? = null,
    val voltage: Int? = null,
    val tracks: Int? = null,
    val usage: String? = null
)

enum class RailFeatureType { TUNNEL, BRIDGE, STATION, HALT }

data class RailFeature(
    /** null bei Bauwerken, für die OSM keinen Namen kennt */
    val name: String?,
    val type: RailFeatureType,
    /** Entfernung entlang der Strecke bis zum Beginn des Features */
    val distanceKm: Double,
    val lengthM: Int? = null
)

data class OsmTrackData(
    val trackInfo: TrackInfo = TrackInfo(),
    /** Tunnel oder Brücke, in/auf der sich der Zug gerade befindet */
    val currentStructure: RailFeature? = null,
    /** Features voraus auf der befahrenen Strecke, nach Entfernung sortiert */
    val features: List<RailFeature> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)
