package com.nruge.iceinfo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Elevator
import androidx.compose.material.icons.filled.Escalator
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.graphics.shapes.RoundedPolygon
import com.nruge.iceinfo.sampleTrainStatus
import com.nruge.iceinfo.ui.theme.ICEInfoTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nruge.iceinfo.R
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nruge.iceinfo.model.FacilityStatus
import com.nruge.iceinfo.model.FacilityType
import com.nruge.iceinfo.model.StationFacility
import com.nruge.iceinfo.model.StationInfo
import com.nruge.iceinfo.model.StationSearchResult
import com.nruge.iceinfo.model.TrainStatus
import com.nruge.iceinfo.model.TrainStop
import com.nruge.iceinfo.ui.theme.onSuccessContainer
import com.nruge.iceinfo.ui.theme.successContainer
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ServiceScreen(
    status: TrainStatus,
    serviceStation: StationInfo?,
    searchResults: List<StationSearchResult>,
    onSearchQueryChange: (String) -> Unit,
    onStationSelect: (StationSearchResult) -> Unit,
    onLoadTrainStation: (evaNr: String, name: String) -> Unit,
    searchFabClicks: Int = 0
) {
    val targetStop = status.stops.find { it.evaNr == status.targetStopEva && !it.passed }
    var searchOpen by remember { mutableStateOf(false) }

    // Such-FAB liegt fix über dem Pager (siehe AppNavigation);
    // handledFabClicks verhindert erneutes Feuern nach Pager-Recreation
    var handledFabClicks by rememberSaveable { mutableIntStateOf(searchFabClicks) }
    LaunchedEffect(searchFabClicks) {
        if (searchFabClicks > handledFabClicks) {
            handledFabClicks = searchFabClicks
            searchOpen = true
        }
    }

    LaunchedEffect(targetStop?.evaNr) {
        if (targetStop != null && serviceStation == null) {
            onLoadTrainStation(targetStop.evaNr, targetStop.name)
        }
    }

    // Bahnhof-Seite im Material-3-Expressive-Stil (App-Farben/Typo bleiben)
    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        motionScheme = MotionScheme.expressive()
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
        when {
            serviceStation == null -> ServiceEmptyState(
                targetStop = targetStop,
                onLoadTrainStation = onLoadTrainStation
            )
            serviceStation.isLoading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { LoadingIndicator() }
            serviceStation.error != null -> ServiceErrorState(message = serviceStation.error)
            else -> StationFacilitiesContent(station = serviceStation)
        }

        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SearchOverlay(
                searchResults = searchResults,
                onSearchQueryChange = onSearchQueryChange,
                onStationSelect = { result ->
                    onStationSelect(result)
                    onSearchQueryChange("")
                    searchOpen = false
                },
                onDismiss = {
                    onSearchQueryChange("")
                    searchOpen = false
                }
            )
        }
    }
    }
}

@Composable
private fun SearchOverlay(
    searchResults: List<StationSearchResult>,
    onSearchQueryChange: (String) -> Unit,
    onStationSelect: (StationSearchResult) -> Unit,
    onDismiss: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(50)
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss(); query = "" }
    ) {
        AnimatedVisibility(
            visible = true,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onSearchQueryChange(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    placeholder = { Text(stringResource(R.string.service_search_station)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = {
                                query = ""
                                onSearchQueryChange("")
                            }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.service_clear))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                if (searchResults.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp
                    ) {
                        Column {
                            searchResults.forEachIndexed { index, result ->
                                ListItem(
                                    headlineContent = { Text(result.name) },
                                    leadingContent = {
                                        Icon(Icons.Default.Train, contentDescription = null)
                                    },
                                    modifier = Modifier.clickable {
                                        onStationSelect(result)
                                        query = ""
                                    }
                                )
                                if (index < searchResults.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Icon in einer Material-Expressive-Form (Cookie, Burst …). */
@Composable
private fun ShapeIcon(
    icon: ImageVector,
    polygon: RoundedPolygon,
    containerColor: Color,
    contentColor: Color,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(polygon.toShape())
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(iconSize))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ServiceEmptyState(
    targetStop: TrainStop?,
    onLoadTrainStation: (evaNr: String, name: String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ShapeIcon(
            icon = Icons.Default.Search,
            polygon = MaterialShapes.Cookie12Sided,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            size = 112.dp,
            iconSize = 48.dp
        )
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.service_select_station_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.service_select_station_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (targetStop != null) {
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { onLoadTrainStation(targetStop.evaNr, targetStop.name) },
                contentPadding = ButtonDefaults.MediumContentPadding,
                modifier = Modifier.heightIn(min = ButtonDefaults.MediumContainerHeight)
            ) {
                Icon(
                    Icons.Default.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.MediumIconSize)
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(targetStop.name, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun ServiceErrorState(message: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ShapeIcon(
                icon = Icons.Default.Warning,
                polygon = MaterialShapes.SoftBurst,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                size = 96.dp,
                iconSize = 40.dp
            )
            Spacer(Modifier.height(16.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StationFacilitiesContent(station: StationInfo) {
    val groupedLive = station.liveFacilities
        .groupBy { it.type }
        .entries
        .sortedBy { it.key.ordinal }

    val listState = rememberLazyListState()
    val isScrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "station_hero") {
                StationHeroCard(station)
            }

            groupedLive.forEach { (type, facilities) ->
                item(key = type.name) {
                    FacilityTypeCard(type = type, facilities = facilities)
                }
            }

            if (station.staticFacilities.isNotEmpty()) {
                item(key = "static") {
                    StaticFacilitiesCard(station.staticFacilities)
                }
            }

            item(key = "source") {
                Text(
                    text = stringResource(R.string.service_source),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                )
            }
        }
        if (isScrolled) HorizontalDivider()
    }
}

/** Kopfkarte: Bahnhofsname + Gesamtstatus der Live-Anlagen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StationHeroCard(station: StationInfo) {
    val total = station.liveFacilities.size
    val active = station.liveFacilities.count { it.status == FacilityStatus.ACTIVE }
    val broken = total - active
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer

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
                        text = stringResource(R.string.service_station_overline),
                        style = MaterialTheme.typography.labelLarge,
                        color = onContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = station.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (total > 0) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        icon = Icons.Default.CheckCircle,
                        text = stringResource(R.string.service_summary_active, active),
                        container = successContainer(),
                        content = onSuccessContainer()
                    )
                    if (broken > 0) {
                        StatusPill(
                            icon = Icons.Default.Warning,
                            text = stringResource(R.string.service_summary_broken, broken),
                            container = MaterialTheme.colorScheme.errorContainer,
                            content = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(icon: ImageVector, text: String, container: Color, content: Color) {
    Surface(shape = CircleShape, color = container) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = content, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Eine Karte je Anlagentyp. Die Kopf-Form zeigt den Status auf einen Blick:
 * ruhiger Cookie = alles in Betrieb, "Burst" in Fehlerfarbe = Störung.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FacilityTypeCard(type: FacilityType, facilities: List<StationFacility>) {
    val active = facilities.filter { it.status == FacilityStatus.ACTIVE }
    val broken = facilities.filter { it.status != FacilityStatus.ACTIVE }
    val hasBroken = broken.isNotEmpty()
    val colors = MaterialTheme.colorScheme

    AppCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShapeIcon(
                    icon = type.icon(),
                    polygon = if (hasBroken) MaterialShapes.SoftBurst else MaterialShapes.Cookie6Sided,
                    containerColor = if (hasBroken) colors.errorContainer else colors.secondaryContainer,
                    contentColor = if (hasBroken) colors.onErrorContainer else colors.onSecondaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Text(
                    text = type.label(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.service_group_count, active.size, facilities.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hasBroken) colors.error else onSuccessContainer(),
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (active.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    active.forEach { facility ->
                        Surface(shape = CircleShape, color = successContainer()) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = onSuccessContainer(),
                                    modifier = Modifier.size(16.dp)
                                )
                                if (facility.label.isNotBlank()) {
                                    Text(
                                        text = facility.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = onSuccessContainer()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            broken.forEach { facility ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = colors.errorContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = facility.label.ifBlank { type.label() },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = colors.onErrorContainer
                            )
                            if (facility.description.isNotEmpty()) {
                                Text(
                                    text = facility.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onErrorContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.service_out_of_order),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.error
                        )
                    }
                }
            }
        }
    }
}

/** Statische Ausstattung (ohne Live-Status) als Chip-Sammlung in einer Karte. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaticFacilitiesCard(types: List<FacilityType>) {
    val colors = MaterialTheme.colorScheme
    AppCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShapeIcon(
                    icon = Icons.Default.Info,
                    polygon = MaterialShapes.Cookie4Sided,
                    containerColor = colors.tertiaryContainer,
                    contentColor = colors.onTertiaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.service_facilities), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.service_static_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                types.forEach { type -> StaticFacilityChip(type) }
            }
        }
    }
}

@Composable
private fun StaticFacilityChip(type: FacilityType) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = type.icon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = type.label(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

private fun FacilityType.icon(): ImageVector = when (this) {
    FacilityType.ELEVATOR  -> Icons.Default.Elevator
    FacilityType.ESCALATOR -> Icons.Default.Escalator
    FacilityType.TOILET    -> Icons.Default.Wc
    FacilityType.WIFI      -> Icons.Default.Wifi
    FacilityType.INFO_DESK -> Icons.Default.SupportAgent
    FacilityType.DEPARTURE_MONITOR -> Icons.Default.Schedule
    FacilityType.RAMP      -> Icons.AutoMirrored.Filled.Accessible
    FacilityType.PARKING   -> Icons.Default.LocalParking
    FacilityType.BIKE_PARKING -> Icons.Default.PedalBike
    FacilityType.WAITING_ROOM -> Icons.Default.Chair
}

@Composable
private fun FacilityType.label(): String = when (this) {
    FacilityType.ELEVATOR         -> stringResource(R.string.facility_elevator)
    FacilityType.ESCALATOR        -> stringResource(R.string.facility_escalator)
    FacilityType.TOILET           -> stringResource(R.string.facility_toilet)
    FacilityType.WIFI             -> stringResource(R.string.facility_wifi)
    FacilityType.INFO_DESK        -> stringResource(R.string.facility_info_desk)
    FacilityType.DEPARTURE_MONITOR -> stringResource(R.string.facility_departure_monitor)
    FacilityType.RAMP             -> stringResource(R.string.facility_ramp)
    FacilityType.PARKING          -> stringResource(R.string.facility_parking)
    FacilityType.BIKE_PARKING     -> stringResource(R.string.facility_bike_parking)
    FacilityType.WAITING_ROOM     -> stringResource(R.string.facility_waiting_room)
}

// ── Previews (Android Studio) ───────────────────────────────────────────────

private val previewStation = StationInfo(
    evaNr = "8000152",
    name = "Hannover Hbf",
    liveFacilities = listOf(
        StationFacility("1", FacilityType.ELEVATOR, "Gleis 1/2", FacilityStatus.ACTIVE),
        StationFacility("2", FacilityType.ELEVATOR, "Gleis 3/4", FacilityStatus.INACTIVE, "Wartungsarbeiten bis 14:00"),
        StationFacility("3", FacilityType.ELEVATOR, "Gleis 5/6", FacilityStatus.ACTIVE),
        StationFacility("4", FacilityType.ELEVATOR, "Gleis 7/8", FacilityStatus.ACTIVE),
        StationFacility("5", FacilityType.ESCALATOR, "Ausgang Ernst-August-Platz", FacilityStatus.ACTIVE),
        StationFacility("6", FacilityType.ESCALATOR, "Gleis 11/12", FacilityStatus.ACTIVE)
    ),
    staticFacilities = listOf(
        FacilityType.TOILET, FacilityType.WIFI, FacilityType.INFO_DESK,
        FacilityType.PARKING, FacilityType.BIKE_PARKING, FacilityType.WAITING_ROOM
    )
)

@Composable
private fun ServicePreviewFrame(station: StationInfo?, dark: Boolean = false) {
    ICEInfoTheme(darkTheme = dark) {
        ServiceScreen(
            status = sampleTrainStatus,
            serviceStation = station,
            searchResults = emptyList(),
            onSearchQueryChange = {},
            onStationSelect = {},
            onLoadTrainStation = { _, _ -> }
        )
    }
}

@Preview(name = "Bahnhof", showBackground = true, widthDp = 400, heightDp = 900)
@Composable
private fun ServiceScreenPreview() = ServicePreviewFrame(previewStation)

@Preview(
    name = "Bahnhof – Dark",
    showBackground = true,
    widthDp = 400,
    heightDp = 900,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ServiceScreenDarkPreview() = ServicePreviewFrame(previewStation, dark = true)

@Preview(name = "Bahnhof – leer", showBackground = true, widthDp = 400, heightDp = 700)
@Composable
private fun ServiceScreenEmptyPreview() = ServicePreviewFrame(null)

@Preview(name = "Bahnhof – Fehler", showBackground = true, widthDp = 400, heightDp = 500)
@Composable
private fun ServiceScreenErrorPreview() =
    ServicePreviewFrame(StationInfo(evaNr = "1", name = "X", error = "Keine Daten verfügbar"))
