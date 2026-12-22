// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRailway
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.*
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.OsmTrackData
import com.nruge.iceinfo.model.PoiItem
import com.nruge.iceinfo.model.TrainStatus
import com.nruge.iceinfo.model.TrainStop
import com.nruge.iceinfo.ui.theme.onSuccessContainer
import com.nruge.iceinfo.ui.theme.rainbowColor
import com.nruge.iceinfo.ui.theme.successContainer
import com.nruge.iceinfo.util.IceUtils
import com.nruge.iceinfo.util.formatRemainingTimeUntil
import java.time.LocalTime
import kotlinx.coroutines.delay

@Composable
internal fun StopDelayLabel(delay: Int) {
    if (delay < 0) {
        Text(
            text = "($delay)",
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            color = rainbowColor()
        )
    } else {
        Text(
            text = "(+$delay)",
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            color = if (delay >= 5) MaterialTheme.colorScheme.error else onSuccessContainer()
        )
    }
}

@Composable
internal fun StopTimePair(
    scheduled: String,
    actual: String,
    delay: Int,
    isPassed: Boolean,
    isNext: Boolean,
    isCancelled: Boolean = false,
    showRelative: Boolean = false,
    referenceTime: LocalTime = LocalTime.now()
) {
    val isEarly = delay < 0 && !isPassed && !isCancelled && actual.isNotEmpty()
    val isDelayed = delay > 0 && !isPassed && !isCancelled && actual.isNotEmpty()
    val displayActual = actual.ifEmpty { scheduled }
    // Relative Zeit immer berechnen (auch wenn gerade die Uhrzeit sichtbar ist),
    // damit beide Varianten ausgemessen werden und die Spalte von Anfang an so
    // breit ist wie die breitere — sonst springt die Streckenlinie beim Wechsel.
    val relativeCandidate = if (!isPassed && !isCancelled) {
        val remaining = formatRemainingTimeUntil(scheduled, delay, referenceTime)
        if (remaining != "--") "in $remaining" else null
    } else {
        null
    }
    val relativeText = relativeCandidate.takeIf { showRelative }

    val relAlpha by animateFloatAsState(
        targetValue = if (relativeText != null) 1f else 0f,
        animationSpec = tween(350),
        label = "time_rel"
    )

    // Keep the last non-null relativeText so the fade-out still renders the old string
    var lastRelativeText by remember { mutableStateOf(relativeCandidate) }
    if (relativeCandidate != null) lastRelativeText = relativeCandidate

    // Box keeps both states always laid out — only alpha changes, layout never moves
    Box(contentAlignment = Alignment.CenterEnd) {
        Row(
            modifier = Modifier.alpha(1f - relAlpha),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = scheduled,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (isNext && !isDelayed && !isEarly && !isCancelled) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    isCancelled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    isDelayed || isEarly -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    isPassed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    else -> MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if ((isDelayed || isEarly || isCancelled) && scheduled.isNotEmpty()) TextDecoration.LineThrough else TextDecoration.None
            )
            if (isEarly) {
                Text(
                    text = displayActual,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = rainbowColor()
                )
            } else {
                Text(
                    text = displayActual,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = if (isDelayed || isNext) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isCancelled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                        isPassed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        isDelayed && delay >= 5 -> MaterialTheme.colorScheme.error
                        else -> onSuccessContainer()
                    },
                    textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None
                )
            }
        }
        Text(
            text = lastRelativeText ?: "",
            modifier = Modifier.alpha(relAlpha),
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = when {
                isDelayed && delay >= 5 -> MaterialTheme.colorScheme.error
                isEarly -> rainbowColor()
                else -> onSuccessContainer()
            }
        )
    }
}

@Composable
fun JourneyScreen(
    status: TrainStatus,
    osmData: OsmTrackData,
    pois: List<PoiItem>,
    isMockMode: Boolean = false,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showRelative by remember { mutableStateOf(false) }
    val referenceTime = if (isMockMode) LocalTime.of(8, 30) else LocalTime.now()
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            showRelative = !showRelative
        }
    }

    val listState = rememberLazyListState()
    val isScrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 } }

    // Strecke-Seite im Material-3-Expressive-Stil (App-Farben/Typo bleiben)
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "card_train") {
                    TrainHeroCard(status)
                }
                item(key = "card_stops") {
                    SectionCard(
                        icon = Icons.AutoMirrored.Filled.List,
                        title = stringResource(R.string.stops_title),
                        polygon = MaterialShapes.Cookie9Sided,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = MaterialTheme.shapes.extraLargeIncreased
                    ) {
                        if (status.stops.isNotEmpty()) {
                            StopTimeline(
                                status = status,
                                showRelative = showRelative,
                                referenceTime = referenceTime,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                            )
                        } else {
                            Text(
                                stringResource(R.string.stops_none),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                            )
                        }
                    }
                }

                // Track section — only when connected and position is available
                if (status.isConnected && (status.latitude != 0.0 || status.longitude != 0.0)) {
                    when {
                        osmData.isLoading -> {
                            item(key = "loading") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LoadingIndicator()
                                }
                            }
                        }

                        osmData.error != null -> {
                            item(key = "error") {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(osmData.error, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }

                        else -> {
                            item(key = "card_track") {
                                SectionCard(
                                    icon = Icons.Default.Train,
                                    title = stringResource(R.string.track_section_track),
                                    polygon = MaterialShapes.Cookie6Sided,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                ) {
                                    TrackPropertiesContent(osmData.trackInfo, osmData.currentStructure)
                                }
                            }

                            item(key = "card_features") {
                                SectionCard(
                                    icon = Icons.Default.Route,
                                    title = stringResource(R.string.track_section_features),
                                    polygon = MaterialShapes.Cookie4Sided,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ) {
                                    if (osmData.features.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.track_no_features),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                                        )
                                    } else {
                                        osmData.features.forEachIndexed { index, feature ->
                                            RailFeatureRow(feature)
                                            if (index < osmData.features.lastIndex) {
                                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            if (pois.isNotEmpty()) {
                                item(key = "card_pois") {
                                    SectionCard(
                                        icon = Icons.Default.Place,
                                        title = stringResource(R.string.pois_title_plain),
                                        polygon = MaterialShapes.Cookie12Sided,
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    ) {
                                        pois.forEachIndexed { index, poi ->
                                            FeatureRow(
                                                label = poi.type.poiLabel(),
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                onContainerColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                name = poi.name,
                                                distanceKm = poi.distance / 1000.0
                                            )
                                            if (index < pois.lastIndex) {
                                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "source") {
                                Text(
                                    text = stringResource(R.string.track_source),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (isScrolled) HorizontalDivider()
        }
    }
}

/**
 * Kopfkarte des Journey-Tabs im Stil der Bahnhofskarte: Zugnummer groß, darunter
 * Strecke sowie Pillen für Baureihe und Pünktlichkeit am nächsten Halt.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TrainHeroCard(status: TrainStatus) {
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val trainName = listOf(status.trainType, status.trainNumber)
        .filter { it.isNotBlank() }.joinToString(" ")
    val origin = status.stops.firstOrNull()?.name
    val destination = status.stops.lastOrNull()?.name ?: status.destination.takeIf { status.stops.isNotEmpty() }
    val series = IceUtils.getIceClassFromSeries(status.series, status.tzn)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = onContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ShapeIcon(
                    icon = Icons.Default.Train,
                    polygon = MaterialShapes.Cookie9Sided,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    size = 60.dp,
                    iconSize = 30.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.journey_train_overline),
                        style = MaterialTheme.typography.labelLarge,
                        color = onContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = trainName.ifBlank { "–" },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (origin != null && destination != null && origin != destination) {
                        Text(
                            text = "$origin → $destination",
                            style = MaterialTheme.typography.bodyMedium,
                            color = onContainer.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            val showDelay = status.isConnected && status.stops.isNotEmpty()
            if (series.isNotEmpty() || showDelay) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (series.isNotEmpty()) {
                        StatusPill(
                            icon = Icons.Default.DirectionsRailway,
                            text = series,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (showDelay) {
                        val delay = status.delayMinutes
                        when {
                            delay >= 6 -> StatusPill(
                                icon = Icons.Default.Schedule,
                                text = stringResource(R.string.journey_delay_minutes, delay),
                                container = MaterialTheme.colorScheme.errorContainer,
                                content = MaterialTheme.colorScheme.onErrorContainer
                            )

                            delay > 0 -> StatusPill(
                                icon = Icons.Default.Schedule,
                                text = stringResource(R.string.journey_delay_minutes, delay),
                                container = MaterialTheme.colorScheme.tertiaryContainer,
                                content = MaterialTheme.colorScheme.onTertiaryContainer
                            )

                            else -> StatusPill(
                                icon = Icons.Default.CheckCircle,
                                text = stringResource(R.string.journeys_on_time),
                                container = successContainer(),
                                content = onSuccessContainer()
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Karte mit Kopfzeile im Stil der Bahnhof-Karten (Aufzüge/Ausstattung):
 * Expressive-Form-Icon + Titel innen, darunter der Inhalt.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SectionCard(
    icon: ImageVector,
    title: String,
    polygon: RoundedPolygon,
    containerColor: Color,
    contentColor: Color,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable ColumnScope.() -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth(), shape = shape) {
        Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
            TrackSectionHeader(
                icon = icon,
                title = title,
                polygon = polygon,
                containerColor = containerColor,
                contentColor = contentColor
            )
        }
        content()
    }
}
