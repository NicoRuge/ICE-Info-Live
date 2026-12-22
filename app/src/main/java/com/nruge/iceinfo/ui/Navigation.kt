// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.TransferWithinAStation
import androidx.compose.ui.graphics.vector.ImageVector
import com.nruge.iceinfo.R

sealed class Screen(val route: String, val icon: ImageVector, @StringRes val labelRes: Int) {
    object Home : Screen("home", Icons.Default.Train, R.string.nav_status)
    object Stops : Screen("stops", Icons.Default.Route, R.string.nav_journey)
    object Service : Screen("service", Icons.Default.Home, R.string.nav_service)
    object Connections : Screen("connections", Icons.Default.TransferWithinAStation, R.string.nav_connections)
    object Journeys : Screen("journeys", Icons.Default.History, R.string.nav_journeys)
}

// Speisekarte und Podcasts sind keine eigenen Tabs — sie hängen als ausklappbare Sektionen am Home-Screen.
// "Meine Fahrten" ist kein Bottom-Tab mehr — nur noch über das Top-Bar-Menü (Overlay).
val navigationItems = listOf(
    Screen.Home,
    Screen.Stops,
    Screen.Service,
    Screen.Connections
)
