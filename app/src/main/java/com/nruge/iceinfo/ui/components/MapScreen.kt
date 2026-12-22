package com.nruge.iceinfo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.OsmTrackData
import com.nruge.iceinfo.model.PoiItem
import com.nruge.iceinfo.model.RailFeature
import com.nruge.iceinfo.model.RailFeatureType
import com.nruge.iceinfo.model.TrackInfo
import com.nruge.iceinfo.model.TrainStatus


@Composable
fun MapScreen(
    status: TrainStatus,
    osmData: OsmTrackData,
    pois: List<PoiItem>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
        when {
            !status.isConnected || (status.latitude == 0.0 && status.longitude == 0.0) ->
                TrackEmptyState()
            osmData.isLoading ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            osmData.error != null ->
                TrackErrorState(message = osmData.error)
            else ->
                TrackContent(osmData = osmData, pois = pois)
        }
    }
}

@Composable
internal fun TrackContent(osmData: OsmTrackData, pois: List<PoiItem>) {
    val features = osmData.features
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TrackSectionHeader(
                icon = Icons.Default.Train,
                title = stringResource(R.string.track_section_track),
                polygon = MaterialShapes.Cookie6Sided,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(8.dp))
            TrackPropertiesCard(osmData.trackInfo, osmData.currentStructure)
        }

        item {
            TrackSectionHeader(
                icon = Icons.Default.Route,
                title = stringResource(R.string.track_section_features),
                polygon = MaterialShapes.Cookie4Sided,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(Modifier.height(8.dp))
            if (features.isEmpty()) {
                Text(
                    text = stringResource(R.string.track_no_features),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    features.forEachIndexed { index, feature ->
                        RailFeatureRow(feature)
                        if (index < features.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }

        if (pois.isNotEmpty()) {
            item {
                TrackSectionHeader(
                    icon = Icons.Default.Place,
                    title = stringResource(R.string.pois_title_plain),
                    polygon = MaterialShapes.Cookie12Sided,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.height(8.dp))
                AppCard(modifier = Modifier.fillMaxWidth()) {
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

        item {
            Text(
                text = stringResource(R.string.track_source),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
internal fun RailFeatureRow(feature: RailFeature) {
    FeatureRow(
        label = feature.type.shortLabel(),
        containerColor = feature.type.containerColor(),
        onContainerColor = feature.type.onContainerColor(),
        name = listOfNotNull(
            feature.name ?: stringResource(R.string.track_feature_unnamed),
            feature.lengthM?.let { lengthLabel(it) }
        ).joinToString(" · "),
        distanceKm = feature.distanceKm
    )
}

/** Hervorgehobene Zeile für den Tunnel / die Brücke, in bzw. auf der der Zug gerade ist. */
@Composable
private fun CurrentStructureBanner(structure: RailFeature) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = structure.type.containerColor(),
        contentColor = structure.type.onContainerColor(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = stringResource(
                    if (structure.type == RailFeatureType.TUNNEL) R.string.track_current_tunnel
                    else R.string.track_current_bridge
                ),
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = listOfNotNull(
                    structure.name ?: structure.type.shortLabel(),
                    structure.lengthM?.let { lengthLabel(it) }
                ).joinToString(" · "),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun lengthLabel(meters: Int): String =
    if (meters >= 1000) "%.1f km".format(meters / 1000.0) else "$meters m"

@Composable
internal fun FeatureRow(
    label: String,
    containerColor: Color,
    onContainerColor: Color,
    name: String,
    distanceKm: Double
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(shape = CircleShape, color = containerColor) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = onContainerColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "%.1f km".format(distanceKm),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun TrackPropertiesCard(trackInfo: TrackInfo, currentStructure: RailFeature?) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        TrackPropertiesContent(trackInfo, currentStructure, Modifier.padding(16.dp))
    }
}

/** Streckeneigenschaften ohne Karte — für die SectionCard im Journey-Tab. */
@Composable
internal fun TrackPropertiesContent(
    trackInfo: TrackInfo,
    currentStructure: RailFeature?,
    modifier: Modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (trackInfo.routeName != null || trackInfo.routeNumber != null) {
            Column {
                trackInfo.routeName?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                trackInfo.routeNumber?.let {
                    Text(
                        text = stringResource(R.string.track_route_number, it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        currentStructure?.let { CurrentStructureBanner(it) }
        TrackPropertyRow(
            icon = Icons.Default.Speed,
            label = stringResource(R.string.track_property_max_speed),
            value = trackInfo.maxSpeed?.let { "$it km/h" } ?: "–"
        )
        HorizontalDivider()
        TrackPropertyRow(
            icon = Icons.Default.Bolt,
            label = stringResource(R.string.track_property_electrified),
            value = electrifiedLabel(trackInfo.electrified, trackInfo.voltage)
        )
        HorizontalDivider()
        TrackPropertyRow(
            icon = Icons.Default.GridView,
            label = stringResource(R.string.track_property_tracks),
            value = trackInfo.tracks?.toString() ?: "–"
        )
        if (trackInfo.usage != null) {
            HorizontalDivider()
            TrackPropertyRow(
                icon = Icons.Default.Route,
                label = stringResource(R.string.track_property_usage),
                value = usageLabel(trackInfo.usage)
            )
        }
    }
}

@Composable
internal fun TrackPropertyRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Sektionsüberschrift im Material-3-Expressive-Stil — wie die Kartenköpfe im Bahnhof-Tab
 * (Aufzüge/Ausstattung): Icon in einer Expressive-Form + Titel.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TrackSectionHeader(
    icon: ImageVector,
    title: String,
    polygon: RoundedPolygon = MaterialShapes.Cookie6Sided,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
    Row(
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
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TrackEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Train,
            contentDescription = null,
            modifier = Modifier.size(52.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.track_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.track_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TrackErrorState(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun RailFeatureType.containerColor(): Color = when (this) {
    RailFeatureType.TUNNEL -> MaterialTheme.colorScheme.secondaryContainer
    RailFeatureType.BRIDGE -> MaterialTheme.colorScheme.tertiaryContainer
    RailFeatureType.STATION -> MaterialTheme.colorScheme.primaryContainer
    RailFeatureType.HALT -> MaterialTheme.colorScheme.surfaceVariant
}

@Composable
internal fun RailFeatureType.onContainerColor(): Color = when (this) {
    RailFeatureType.TUNNEL -> MaterialTheme.colorScheme.onSecondaryContainer
    RailFeatureType.BRIDGE -> MaterialTheme.colorScheme.onTertiaryContainer
    RailFeatureType.STATION -> MaterialTheme.colorScheme.onPrimaryContainer
    RailFeatureType.HALT -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
internal fun RailFeatureType.shortLabel(): String = when (this) {
    RailFeatureType.TUNNEL -> stringResource(R.string.track_feature_tunnel)
    RailFeatureType.BRIDGE -> stringResource(R.string.track_feature_bridge)
    RailFeatureType.STATION -> stringResource(R.string.track_feature_station)
    RailFeatureType.HALT -> stringResource(R.string.track_feature_halt)
}

internal fun String.poiLabel(): String = when (this) {
    "CITY" -> "Stadt"
    "RIVER" -> "Fluss"
    "LAKE" -> "See"
    "MOUNTAIN" -> "Berg"
    "MONUMENT" -> "Sehenswürdigkeit"
    "FOREST" -> "Wald"
    "CASTLE" -> "Schloss"
    "CHURCH" -> "Kirche"
    else -> this.lowercase().replaceFirstChar { it.uppercase() }
}

internal fun electrifiedLabel(electrified: String?, voltage: Int?): String {
    if (electrified == null) return "–" // unbekannt, nicht "ohne Oberleitung"
    if (electrified == "no") return "Nicht elektrifiziert"
    val type = when (electrified) {
        "contact_line" -> "Oberleitung"
        "rail" -> "Stromschiene"
        "4th_rail" -> "4. Schiene"
        "yes" -> "Elektrifiziert"
        else -> electrified
    }
    val voltageStr = when {
        voltage == null -> ""
        voltage >= 1000 -> " · ${voltage / 1000} kV"
        else -> " · $voltage V"
    }
    return "$type$voltageStr"
}

internal fun usageLabel(usage: String): String = when (usage) {
    "main" -> "Hauptstrecke"
    "branch" -> "Nebenstrecke"
    "industrial" -> "Industriegleis"
    "tourism" -> "Touristikbahn"
    "military" -> "Militärstrecke"
    else -> usage
}
