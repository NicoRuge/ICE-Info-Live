// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.model

/**
 * Zentraler Verbindungszustand der App — einzige Quelle für NoWifi-Overlay,
 * Bottom-Navigation, Status-Badge und Fehler-Popup (siehe MainViewModel.connectionState).
 * Priorität bei der Ableitung: Demo > Live > Reconnecting > ApiUnreachable > NoTrainWifi.
 */
enum class ConnectionState {
    /** Demo-/Mock-Modus mit Beispieldaten. */
    DEMO,

    /** Bordportal liefert Daten. */
    LIVE,

    /** Im Zug-WLAN, Portal kurz weg — innerhalb des Gnadenfensters nach der letzten Verbindung. */
    RECONNECTING,

    /** Im Zug-WLAN, aber das Bordportal antwortet nicht. */
    API_UNREACHABLE,

    /** Nicht im Zug-WLAN. */
    NO_TRAIN_WIFI;

    /** Live-Daten (echt oder Demo) stehen zur Verfügung. */
    val hasData: Boolean get() = this == LIVE || this == DEMO
}
