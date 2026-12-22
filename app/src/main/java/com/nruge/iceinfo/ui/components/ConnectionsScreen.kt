// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.TransferWithinAStation
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.ConnectingTrain
import com.nruge.iceinfo.model.Departure
import com.nruge.iceinfo.model.TrainStatus
import com.nruge.iceinfo.ui.theme.onSuccessContainer
import com.nruge.iceinfo.ui.theme.onWarningContainer
import com.nruge.iceinfo.ui.theme.rainbowColor
import com.nruge.iceinfo.ui.theme.successContainer
import com.nruge.iceinfo.ui.theme.warningContainer
import com.nruge.iceinfo.util.formatRemainingTimeUntil
import java.time.LocalTime
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectionsScreen(
    status: TrainStatus,
    connections: List<ConnectingTrain>,
    departures: List<Departure> = emptyList(),
    isMockMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val targetStop = status.stops.find { it.evaNr == status.targetStopEva && !it.passed }
    val stationName = targetStop?.name ?: status.nextStop

    val missed = connections.filter { !it.reachable }
    val tight = connections.filter { it.reachable && it.transferMinutes != null && it.transferMinutes < 5 }
    val reachable = connections.filter { it.reachable && (it.transferMinutes == null || it.transferMinutes >= 5) }

    // Live-Betrieb: Das Bordportal liefert keine Anschlüsse mehr — dann wird die
    // Abfahrtstafel (ab Ankunft am gewählten Halt) selbst nach Umstiegszeit gruppiert.
    val useDepartureBoard = connections.isEmpty()
    val arrivalMs = (targetStop ?: status.stops.firstOrNull { !it.passed })?.effectiveArrivalMs ?: 0L
    val boardEntries = if (useDepartureBoard) {
        departures.map { dep ->
            val transfer = if (arrivalMs > 0L && dep.plannedMs > 0L) {
                ((dep.plannedMs + dep.delayMinutes * 60_000L - arrivalMs) / 60_000L).toInt()
            } else {
                null
            }
            dep to transfer
        }
    } else {
        emptyList()
    }
    val hasTransferInfo = boardEntries.any { it.second != null }
    val depMissed = boardEntries.filter { (dep, t) -> dep.cancelled || (t != null && t < 0) }
    val depTight = boardEntries.filter { (dep, t) -> !dep.cancelled && t != null && t in 0..4 }
    val depReachable = boardEntries.filter { (dep, t) -> !dep.cancelled && (t == null || t >= 5) }

    var showRelative by remember { mutableStateOf(false) }
    val referenceTime = if (isMockMode) LocalTime.of(8, 30) else LocalTime.now()
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            showRelative = !showRelative
        }
    }

    val listState = rememberLazyListState()
    val isScrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 } }

    // Anschluss-Seite im Material-3-Expressive-Stil (App-Farben/Typo bleiben)
    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        motionScheme = MotionScheme.expressive()
    ) {
        Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Station header (Hero-Karte)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLargeIncreased,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ShapeIcon(
                                icon = Icons.Default.TransferWithinAStation,
                                polygon = MaterialShapes.Cookie9Sided,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                size = 60.dp,
                                iconSize = 30.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.connections_overline),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = stationName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val stop = targetStop ?: status.stops.firstOrNull { !it.passed }
                                if (stop != null && stop.scheduledArrival.isNotEmpty()) {
                                    val isDelayed = stop.delayMinutes > 0
                                    val displayTime = stop.actualArrival.ifEmpty { stop.scheduledArrival }
                                    val relativeArrival = formatRemainingTimeUntil(stop.scheduledArrival, stop.delayMinutes, referenceTime)
                                        .takeIf { it != "--" }?.let { "in $it" }
                                    val headerRelAlpha by animateFloatAsState(
                                        targetValue = if (showRelative && relativeArrival != null) 1f else 0f,
                                        animationSpec = tween(350),
                                        label = "arrival_header_alpha"
                                    )
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        Row(
                                            modifier = Modifier.alpha(1f - headerRelAlpha),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = stringResource(R.string.connections_arrival, stop.scheduledArrival),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isDelayed) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                                },
                                                textDecoration = if (isDelayed) TextDecoration.LineThrough else TextDecoration.None
                                            )
                                            if (isDelayed) {
                                                Text(
                                                    text = displayTime,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (stop.delayMinutes < 0) {
                                                        rainbowColor()
                                                    } else if (stop.delayMinutes >= 5) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        onSuccessContainer()
                                                    }
                                                )
                                            }
                                        }
                                        Text(
                                            text = relativeArrival ?: "",
                                            modifier = Modifier.alpha(headerRelAlpha),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = when {
                                                stop.delayMinutes < 0 -> rainbowColor()
                                                stop.delayMinutes >= 5 -> MaterialTheme.colorScheme.error
                                                else -> onSuccessContainer()
                                            }
                                        )
                                    }
                                }
                            }
                        } // Row
                    } // Card
                }

                if (connections.isEmpty() && departures.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 32.dp, start = 16.dp, end = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ShapeIcon(
                                icon = Icons.Default.DirectionsTransit,
                                polygon = MaterialShapes.Cookie12Sided,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                size = 96.dp,
                                iconSize = 40.dp
                            )
                            Text(
                                text = stringResource(R.string.connections_none),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (reachable.isNotEmpty()) {
                    item(key = "group_reachable") {
                        ConnectionSection(reachable, Icons.Default.CheckCircle, stringResource(R.string.connections_section_reachable), successContainer(), onSuccessContainer(), MaterialShapes.Cookie6Sided) { conn -> ConnectionCardContent(conn, showRelative, referenceTime) }
                    }
                }

                if (tight.isNotEmpty()) {
                    item(key = "group_tight") {
                        ConnectionSection(tight, Icons.Default.Warning, stringResource(R.string.connections_section_tight), warningContainer(), onWarningContainer(), MaterialShapes.SoftBurst) { conn -> ConnectionCardContent(conn, showRelative, referenceTime) }
                    }
                }

                if (missed.isNotEmpty()) {
                    item(key = "group_missed") {
                        ConnectionSection(missed, Icons.Default.Cancel, stringResource(R.string.connections_section_missed), MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, MaterialShapes.Burst) { conn -> ConnectionCardContent(conn, showRelative, referenceTime) }
                    }
                }

                if (!useDepartureBoard && departures.isNotEmpty()) {
                    item(key = "group_departures") {
                        ConnectionSection(departures, Icons.Default.DirectionsTransit, stringResource(R.string.connections_section_departures), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, MaterialShapes.Cookie4Sided) { dep -> DepartureCardContent(dep, showRelative, referenceTime) }
                    }
                }

                if (useDepartureBoard && boardEntries.isNotEmpty()) {
                    if (!hasTransferInfo) {
                        // Keine Ankunfts-/Abfahrtszeiten in Epoch-Form → flache Abfahrtstafel
                        item(key = "group_dep_board") {
                            ConnectionSection(departures, Icons.Default.DirectionsTransit, stringResource(R.string.connections_section_departures_board), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, MaterialShapes.Cookie4Sided) { dep -> DepartureCardContent(dep, showRelative, referenceTime) }
                        }
                    } else {
                        if (depReachable.isNotEmpty()) {
                            item(key = "group_dep_reachable") {
                                ConnectionSection(depReachable, Icons.Default.CheckCircle, stringResource(R.string.connections_section_reachable), successContainer(), onSuccessContainer(), MaterialShapes.Cookie6Sided) { (dep, transfer) ->
                                    DepartureCardContent(dep, showRelative, referenceTime, transferMinutes = transfer)
                                }
                            }
                        }
                        if (depTight.isNotEmpty()) {
                            item(key = "group_dep_tight") {
                                ConnectionSection(depTight, Icons.Default.Warning, stringResource(R.string.connections_section_tight), warningContainer(), onWarningContainer(), MaterialShapes.SoftBurst) { (dep, transfer) ->
                                    DepartureCardContent(dep, showRelative, referenceTime, transferMinutes = transfer)
                                }
                            }
                        }
                        if (depMissed.isNotEmpty()) {
                            item(key = "group_dep_missed") {
                                ConnectionSection(depMissed, Icons.Default.Cancel, stringResource(R.string.connections_section_missed), MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, MaterialShapes.Burst) { (dep, transfer) ->
                                    DepartureCardContent(dep, showRelative, referenceTime, transferMinutes = transfer)
                                }
                            }
                        }
                    }
                }
            }
            if (isScrolled) HorizontalDivider()
        } // Box
    } // MaterialExpressiveTheme
}

/**
 * Eine Karte je Abschnitt (Erreichbar / Knapp / Verpasst / Abfahrten) — analog zu
 * den Anlagen-Karten der Bahnhof-Seite: Kopfzeile mit Form-Icon in Statusfarbe,
 * Titel und Anzahl, darunter die Verbindungen durch Linien getrennt.
 */
@Composable
private fun <T> ConnectionSection(
    items: List<T>,
    icon: ImageVector,
    title: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    polygon: androidx.graphics.shapes.RoundedPolygon,
    itemContent: @Composable (T) -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShapeIcon(
                icon = icon,
                polygon = polygon,
                containerColor = containerColor,
                contentColor = contentColor,
                size = 44.dp,
                iconSize = 22.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = items.size.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items.forEachIndexed { index, item ->
            itemContent(item)
            if (index < items.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
