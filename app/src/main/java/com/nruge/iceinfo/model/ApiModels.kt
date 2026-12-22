// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.model

import kotlinx.serialization.Serializable

@Serializable
data class StatusResponse(
    val speed: Double = 0.0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val tzn: String = "",
    val series: String = "",
    val wagonClass: String = "",
    val connectivity: Connectivity? = null,
    // Für den Status-only-Modus, wenn /tripInfo/trip nicht verfügbar ist.
    val trainType: String = "",
    // Kommt je nach Firmware als Zahl (585) oder String — daher JsonPrimitive.
    val vzn: kotlinx.serialization.json.JsonPrimitive? = null
)

@Serializable
data class Connectivity(
    val currentState: String = "",
    val nextState: String? = null,
    val remainingTimeSeconds: Int? = null
)

/**
 * Neues Trip-Format von `/api1/rs/trip` (seit Dez 2026; `/api1/rs/tripInfo/trip` liefert 404).
 * Flach, ohne Distanzen und ohne Stations-Koordinaten; pro Halt nur EIN Ereignis.
 * Wird über `util/PortalTripMapper.kt` ins alte [TripInfo] übersetzt.
 */
@Serializable
data class PortalTrip(
    val displayValue: String = "",
    val vzn: String = "",
    val actualFirstStop: Int = 0,
    val actualLastStop: Int = 0,
    val actualNextStop: Int = 0,
    /** Fortschritt in Prozent — zeitbasiert, nicht streckenbasiert. */
    val progress: Int = 0,
    val stops: List<PortalStop> = emptyList()
)

@Serializable
data class PortalStop(
    /** "ARRIVAL" oder "DEPARTURE" (nur Starthalt). */
    val eventType: String = "",
    val stationName: String = "",
    val stationEvaNumber: String = "",
    /** ISO-8601 in UTC, z.B. "2026-12-03T10:49:00Z". */
    val scheduledTime: String? = null,
    val actualTime: String? = null,
    val scheduledPlatform: String? = null,
    val actualPlatform: String? = null,
    val cancelled: Boolean = false,
    val additional: Boolean = false,
    val passengerChangeAllowed: Boolean = true,
    val notifications: List<PortalNotification> = emptyList()
)

@Serializable
data class PortalNotification(
    val code: String = "",
    val text: String = ""
)

@Serializable
data class TripResponse(
    val trip: TripInfo? = null
)

@Serializable
data class TripInfo(
    val trainType: String = "ICE",
    val vzn: String = "",
    val actualPosition: Int = 0,
    val stops: List<ApiStop> = emptyList()
)

@Serializable
data class ApiStop(
    val station: Station? = null,
    val info: StopInfo? = null,
    val timetable: Timetable? = null,
    val track: Track? = null,
    val delayReasons: List<DelayReason>? = null,
    // Ausfall kommt i.d.R. über info.status (siehe StopInfo)
    val cancelled: Boolean = false
)

@Serializable
data class Station(
    val name: String = "",
    val evaNr: String = "",
    val geocoordinates: Geocoordinates? = null
)

@Serializable
data class Geocoordinates(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

@Serializable
data class StopInfo(
    val passed: Boolean = false,
    val distance: Int = 0,
    val distanceFromStart: Int = 0,
    // 0 = regulärer Halt, 1 = entfällt, 2 = Zusatzhalt (verifiziert per Debug-Report 2026-07-19)
    val status: Int = 0
)

@Serializable
data class Timetable(
    val scheduledArrivalTime: Long = 0,
    val actualArrivalTime: Long = 0,
    val scheduledDepartureTime: Long = 0,
    val actualDepartureTime: Long = 0
)

@Serializable
data class Track(
    val actual: String = "",
    val scheduled: String = ""
) {
    /** Gleis wurde geändert, wenn Soll- und Ist-Gleis beide vorhanden sind und sich unterscheiden. */
    val changed: Boolean
        get() = scheduled.isNotEmpty() && actual.isNotEmpty() && scheduled != actual
}

@Serializable
data class DelayReason(
    val text: String = ""
)

@Serializable
data class ConnectionResponse(
    val connections: List<ApiConnection>? = null
)

@Serializable
data class ApiConnection(
    val trainType: String = "",
    val vzn: String = "",
    val finalStation: String = "",
    val timetable: Timetable? = null,
    val track: Track? = null,
    val missed: Boolean = false
)

@Serializable
data class Coach(
    val coachNumber: Int = 0,
    val hasFirstClass: Boolean = false,
    val hasSecondClass: Boolean = false,
    /** Fahrzeugkategorie aus der DB Wagenreihungs-API.
     *  z.B. LOCOMOTIVE, PASSENGERCARRIAGE_FIRST_CLASS, HALFDININGCAR_ECONOMY_CLASS, CONTROLCAR_* */
    val vehicleCategory: String = "",
    /** Bahnsteig-Sektor aus der DB Wagenreihungs-API, z.B. "A", "B", "C" */
    val sector: String = "",
    /** Ausstattungs-Merkmale des Wagens aus der DB Wagenreihungs-API.
     *  Bekannte Werte: ZONE_QUIET, ZONE_FAMILY, ZONE_PHONE,
     *  BIKE_SPACE, CABIN_INFANT, WHEELCHAIR_SPACE, SEATS_BAHN_COMFORT */
    val amenities: Set<String> = emptySet(),
    /** Wagen ist gesperrt (API-Status != "OPEN", z.B. "CLOSED") – kein Einstieg möglich. */
    val isClosed: Boolean = false
)

// ─── DB Wagenreihungs-API (bahn.de) ───────────────────────────────────────────

@Serializable
data class WagenreihungResponse(
    val departurePlatform: String = "",
    val departurePlatformSchedule: String = "",
    val groups: List<WagenreihungGroup> = emptyList(),
    /** z.B. "DIFFERS_FROM_SCHEDULE", wenn die Reihung heute vom Plan abweicht
     *  (verkürzter Zug, fehlende/zusätzliche Wagen, andere Reihenfolge). */
    val sequenceStatus: String = ""
)

@Serializable
data class WagenreihungGroup(
    /** Triebzugnummer des Zugteils, z.B. "ICE9212" (gleiches Format wie `tzn` im Bordportal). */
    val name: String = "",
    val vehicles: List<WagenreihungVehicle> = emptyList()
)

@Serializable
data class WagenreihungVehicle(
    val wagonIdentificationNumber: Int = 0,
    val vehicleID: String = "",
    val status: String = "OPEN",
    /** FORWARDS/BACKWARDS relativ zur Fahrtrichtung — flippt an einem Wende-Halt. */
    val orientation: String = "",
    val type: WagenreihungVehicleType = WagenreihungVehicleType(),
    val platformPosition: WagenreihungPlatformPosition = WagenreihungPlatformPosition(),
    val amenities: List<WagenreihungAmenity> = emptyList()
)

@Serializable
data class WagenreihungAmenity(
    val type: String = "",
    val status: String = "AVAILABLE",
    val amount: Int = 0
)

@Serializable
data class WagenreihungVehicleType(
    val category: String = "",
    val hasFirstClass: Boolean = false,
    val hasEconomyClass: Boolean = false
)

@Serializable
data class WagenreihungPlatformPosition(
    val sector: String = "",
    val start: Double = 0.0,
    val end: Double = 0.0
)

@Serializable
data class CoachList(
    val coaches: List<Coach> = emptyList()
)

@Serializable
data class CoachConfigResponse(
    val coachList: CoachList? = null
)

// ─── ICE-Bordportal Podcasts (/api1/rs/page/podcasts) ─────────────────────────

/** Domänenmodell eines Podcasts für die Unterhaltungs-Sektion. */
data class Podcast(
    val title: String,
    /** Kategorie/Genre aus dem Portal, z.B. "Unterhaltung, Wissen & Wissenschaft". */
    val category: String = "",
    /** Relativer Portal-Pfad, z.B. "/podcasts/aha-alltagswissen". */
    val href: String,
    /** Relativer Bildpfad, z.B. "img/podcast/…jpg" (ohne Host). */
    val imageUrl: String = "",
    /** Anzahl verfügbarer Folgen. 0 = unbekannt. */
    val episodes: Int = 0,
    /** Optionales Band, z.B. "Neue Folge". Leer = keines. */
    val badge: String = ""
)

@Serializable
data class PodcastPageResponse(
    val teaserGroups: List<PodcastTeaserGroup> = emptyList()
)

@Serializable
data class PodcastTeaserGroup(
    val items: List<PodcastTeaser> = emptyList()
)

@Serializable
data class PodcastTeaser(
    val title: String = "",
    val subtitle: String = "",
    val episodes: Int = 0,
    val navigation: PodcastNavigation? = null,
    val picture: PodcastPicture? = null,
    val marker: PodcastMarker? = null
)

@Serializable
data class PodcastNavigation(val href: String = "")

@Serializable
data class PodcastPicture(val images: List<PodcastImage> = emptyList())

@Serializable
data class PodcastImage(val src: String = "")

@Serializable
data class PodcastMarker(val text: String = "")

// ─── Podcast-Folgen (Detailseite /api1/rs/page/podcasts/{slug}) ───────────────

/** Einzelne Podcast-Folge für die Detail-Ansicht. */
data class PodcastEpisode(
    val title: String,
    /** Laufzeit in Sekunden. 0 = unbekannt. */
    val durationSec: Int = 0,
    val description: String = "",
    val serialNumber: Int = 0
)

@Serializable
data class PodcastDetailResponse(
    val files: List<PodcastFile> = emptyList()
)

@Serializable
data class PodcastFile(
    val title: String = "",
    val duration: Int = 0,
    val description: String = "",
    val serialNumber: Int = 0
)
