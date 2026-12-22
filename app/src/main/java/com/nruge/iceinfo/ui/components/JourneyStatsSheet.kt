// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.SavedJourney
import com.nruge.iceinfo.util.IceUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun JourneyStatsSheet(
    journeys: List<SavedJourney>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Jahresfilter: null = alle Jahre
    var selectedYear by rememberSaveable { mutableStateOf<String?>(null) }
    val years = remember(journeys) {
        journeys.mapNotNull { it.date.takeLast(4).toIntOrNull()?.toString() }
            .distinct()
            .sortedDescending()
    }
    val visible = remember(journeys, selectedYear) {
        selectedYear?.let { y -> journeys.filter { it.date.endsWith(y) } } ?: journeys
    }

    val unknownSeries = stringResource(R.string.stats_unknown_series)
    val stats = remember(visible, unknownSeries) { computeStats(visible, unknownSeries) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        // Sheet im Material-3-Expressive-Stil (App-Farben/Typo bleiben)
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            motionScheme = MotionScheme.expressive()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp)
            ) {
                // ── Header ────────────────────────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.journeys_stats),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(onClick = onDismiss, shapes = IconButtonDefaults.shapes()) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                    }
                }

                // ── Jahresfilter (Expressive-Toggle-Buttons) ──────────────────
                if (years.size > 1) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            ToggleButton(
                                checked = selectedYear == null,
                                onCheckedChange = { selectedYear = null },
                                shapes = ToggleButtonDefaults.shapes()
                            ) { Text(stringResource(R.string.journeys_filter_all)) }
                        }
                        items(years) { year ->
                            ToggleButton(
                                checked = selectedYear == year,
                                onCheckedChange = {
                                    selectedYear = if (selectedYear == year) null else year
                                },
                                shapes = ToggleButtonDefaults.shapes()
                            ) { Text(year) }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // ── Hero: Fahrten + Kilometer ─────────────────────────────
                    StatsHeroCard(count = stats.count, totalKm = stats.totalKm)

                    // ── Highlights ────────────────────────────────────────────
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HighlightCard(
                            icon = Icons.Default.Schedule,
                            polygon = MaterialShapes.Cookie6Sided,
                            label = stringResource(R.string.stats_time_on_train),
                            value = formatMinutes(stats.totalMinutes),
                            modifier = Modifier.weight(1f)
                        )
                        HighlightCard(
                            icon = Icons.Default.HourglassBottom,
                            polygon = MaterialShapes.SoftBurst,
                            label = stringResource(R.string.stats_total_delay),
                            value = formatMinutes(stats.totalDelayMinutes),
                            emphasize = stats.totalDelayMinutes > 0,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HighlightCard(
                            icon = Icons.Default.CheckCircle,
                            polygon = MaterialShapes.Cookie4Sided,
                            label = stringResource(R.string.stats_punctuality),
                            value = stats.punctualityPercent?.let { "$it %" } ?: "–",
                            modifier = Modifier.weight(1f)
                        )
                        HighlightCard(
                            icon = Icons.Default.Eco,
                            polygon = MaterialShapes.Clover4Leaf,
                            label = stringResource(R.string.stats_co2_saved),
                            value = formatCo2(stats.co2SavedKg),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    stats.totalSpentEuro?.let { spent ->
                        HighlightCard(
                            icon = Icons.Default.Euro,
                            polygon = MaterialShapes.Cookie9Sided,
                            label = stringResource(R.string.stats_spent),
                            value = "%.2f €".format(spent).replace('.', ','),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // ── Rekorde ───────────────────────────────────────────────
                    stats.topSpeedJourney?.let { j ->
                        RecordCard(
                            icon = Icons.Default.Speed,
                            polygon = MaterialShapes.Burst,
                            label = stringResource(R.string.stats_top_speed),
                            value = "${j.topSpeedKmh} km/h",
                            detail = "${j.trainType} ${j.trainNumber} · ${j.date}"
                        )
                    }
                    stats.longestJourney?.let { j ->
                        RecordCard(
                            icon = Icons.Default.Route,
                            polygon = MaterialShapes.Cookie9Sided,
                            label = stringResource(R.string.stats_longest_journey),
                            value = "${j.distanceKm} km",
                            detail = "${j.originStation} → ${j.destinationStation} · ${j.date}"
                        )
                    }

                    // ── Kilometer je Baureihe ─────────────────────────────────
                    KmBarSection(
                        title = stringResource(R.string.stats_km_by_series),
                        entries = stats.kmBySeries
                    )

                    // ── Kilometer je Zugtyp ───────────────────────────────────
                    KmBarSection(
                        title = stringResource(R.string.stats_km_by_type),
                        entries = stats.kmByType
                    )

                    // ── Meistgefahrene Strecke ────────────────────────────────
                    stats.topRoute?.let { (origin, destination, count) ->
                        RecordCard(
                            icon = Icons.Default.Star,
                            polygon = MaterialShapes.Sunny,
                            label = stringResource(R.string.stats_top_route),
                            value = "$origin → $destination",
                            detail = "$count×",
                            valueStyle = MaterialTheme.typography.titleSmall
                        )
                    }
                }

                Spacer(modifier = Modifier.navigationBarsPadding().height(16.dp))
            }
        } // MaterialExpressiveTheme
    }
}

// ── UI-Bausteine ─────────────────────────────────────────────────────────────

/** Große Primärkarte oben: Anzahl Fahrten + Gesamtkilometer. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatsHeroCard(count: Int, totalKm: Int) {
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = onContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ShapeIcon(
                icon = Icons.Default.BarChart,
                polygon = MaterialShapes.Cookie9Sided,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                size = 60.dp,
                iconSize = 30.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "%,d km".format(totalKm).replace(',', '.'),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
                Text(
                    text = pluralStringResource(R.plurals.journeys_count, count, count),
                    style = MaterialTheme.typography.titleMedium,
                    color = onContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun HighlightCard(
    icon: ImageVector,
    polygon: RoundedPolygon,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShapeIcon(
                icon = icon,
                polygon = polygon,
                containerColor = if (emphasize) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                contentColor = if (emphasize) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                size = 36.dp,
                iconSize = 18.dp
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (emphasize) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecordCard(
    icon: ImageVector,
    polygon: RoundedPolygon,
    label: String,
    value: String,
    detail: String,
    valueStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleLarge
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ShapeIcon(
                icon = icon,
                polygon = polygon,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                size = 48.dp,
                iconSize = 24.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = valueStyle,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun KmBarSection(
    title: String,
    entries: List<Pair<String, Int>>
) {
    if (entries.isEmpty()) return
    val maxKm = entries.maxOf { it.second }.coerceAtLeast(1)

    // Balken wachsen beim Öffnen/Filtern mit Expressive-Federung auf
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            entries.forEach { (label, km) ->
                val fraction by animateFloatAsState(
                    targetValue = if (revealed) km.toFloat() / maxKm else 0f,
                    animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
                    label = "kmBar"
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.width(110.dp),
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = CircleShape
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                .height(12.dp)
                                .background(MaterialTheme.colorScheme.primary, shape = CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "$km km",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ── Berechnung ───────────────────────────────────────────────────────────────

private data class JourneyStats(
    val count: Int,
    val totalKm: Int,
    val totalMinutes: Int,
    val totalDelayMinutes: Int,
    val punctualityPercent: Int?,
    val topSpeedJourney: SavedJourney?,
    val longestJourney: SavedJourney?,
    val kmBySeries: List<Pair<String, Int>>,
    val kmByType: List<Pair<String, Int>>,
    val topRoute: Triple<String, String, Int>?,
    val totalSpentEuro: Double?,
    val co2SavedKg: Int
)

private fun computeStats(journeys: List<SavedJourney>, unknownSeriesLabel: String): JourneyStats {
    val totalKm = journeys.sumOf { it.distanceKm.coerceAtLeast(0) }

    val kmBySeries = journeys
        .filter { it.distanceKm > 0 }
        .groupBy {
            IceUtils.getIceClassFromSeries(it.series, it.tzn.ifBlank { null })
                .ifBlank { unknownSeriesLabel }
        }
        .mapValues { (_, js) -> js.sumOf { it.distanceKm } }
        .toList()
        .sortedByDescending { it.second }
        // Nur zeigen, wenn mindestens eine Baureihe bekannt ist
        .takeIf { entries -> entries.any { it.first != unknownSeriesLabel } }
        ?: emptyList()

    val kmByType = journeys
        .filter { it.distanceKm > 0 && it.trainType.isNotBlank() }
        .groupBy { it.trainType }
        .mapValues { (_, js) -> js.sumOf { it.distanceKm } }
        .toList()
        .sortedByDescending { it.second }
        // Nur interessant, wenn mehr als ein Zugtyp vorkommt
        .takeIf { it.size > 1 }
        ?: emptyList()

    val topRoute = journeys
        .groupBy { it.originStation to it.destinationStation }
        .maxByOrNull { it.value.size }
        ?.takeIf { it.value.size > 1 }
        ?.let { Triple(it.key.first, it.key.second, it.value.size) }

    val spentValues = journeys.mapNotNull { parseEuro(it.price) }
    // UBA-Emissionsfaktoren pro Personen-km: Pkw ~166 g, Fernverkehr Bahn ~29 g
    val co2SavedKg = (totalKm * 0.137).toInt()

    return JourneyStats(
        count = journeys.size,
        totalKm = totalKm,
        totalMinutes = journeys.sumOf { it.durationMinutes.coerceAtLeast(0) },
        totalDelayMinutes = journeys.sumOf { it.delayMinutes.coerceAtLeast(0) },
        punctualityPercent = if (journeys.isEmpty()) {
            null
        } else {
            (100.0 * journeys.count { it.delayMinutes < 6 } / journeys.size).toInt()
        },
        topSpeedJourney = journeys.filter { it.topSpeedKmh > 0 }.maxByOrNull { it.topSpeedKmh },
        longestJourney = journeys.filter { it.distanceKm > 0 }.maxByOrNull { it.distanceKm },
        kmBySeries = kmBySeries,
        kmByType = kmByType,
        topRoute = topRoute,
        totalSpentEuro = spentValues.takeIf { it.isNotEmpty() }?.sum(),
        co2SavedKg = co2SavedKg
    )
}

/** Extrahiert einen Euro-Betrag aus dem Freitext-Preisfeld ("39,90 €" → 39.90). */
private fun parseEuro(raw: String): Double? {
    if (raw.isBlank()) return null
    val match = Regex("""(\d+(?:[.,]\d{1,2})?)""").find(raw) ?: return null
    return match.groupValues[1].replace(',', '.').toDoubleOrNull()
}

private fun formatMinutes(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return when {
        h >= 100 -> "$h h"
        h > 0 -> "$h h $m min"
        else -> "$m min"
    }
}

private fun formatCo2(kg: Int): String = if (kg >= 1000) "%.1f t".format(kg / 1000.0).replace('.', ',') else "$kg kg"
