// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.ConnectionState
import com.nruge.iceinfo.util.SettingsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Feedback-Link aus dem 3-Punkt-Menü. Eigene Subdomain, die per Cloudflare-Redirect-Regel
 * auf das eigentliche Formular (Tally) zeigt – so lässt sich das Ziel später
 * austauschen, ohne ein App-Update zu veröffentlichen.
 */
private const val FEEDBACK_URL = "https://feedback.iceinfo.de"

private fun openFeedback(context: android.content.Context) {
    // Tally übernimmt Query-Parameter in gleichnamige "Hidden Fields" des Formulars.
    val uri = android.net.Uri.parse(FEEDBACK_URL).buildUpon()
        .appendQueryParameter("version", com.nruge.iceinfo.BuildConfig.VERSION_NAME)
        .appendQueryParameter("android", android.os.Build.VERSION.RELEASE)
        .appendQueryParameter("device", "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
        .build()
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
    try {
        context.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, R.string.feedback_no_browser, android.widget.Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    connectionState: ConnectionState,
    serviceRunning: Boolean,
    isRecording: Boolean = false,
    onSaveRecording: () -> Unit = {},
    onCancelRecording: () -> Unit = {},
    onToggleService: () -> Unit,
    onShareTrip: (() -> Unit)? = null,
    onExitDemo: () -> Unit,
    onStartDemo: () -> Unit,
    onShowSettings: () -> Unit,
    onShowInfo: () -> Unit,
    onShowChangelog: () -> Unit,
    onShowJourneys: () -> Unit,
    onShowConnections: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    showScrollDivider: Boolean = true,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    val isMockMode = connectionState == ConnectionState.DEMO
    val hasData = connectionState.hasData
    val barContainerColor = MaterialTheme.colorScheme.surfaceContainer
    val barContentColor = MaterialTheme.colorScheme.onSurface
    val scrolledFraction = scrollBehavior?.state?.overlappedFraction ?: 0f
    var showPrideDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var prideFlagHidden by remember {
        mutableStateOf(SettingsManager.isPrideFlagHidden(context))
    }
    val coroutineScope = rememberCoroutineScope()

    if (showPrideDialog) {
        PrideDialog(onDismiss = { showPrideDialog = false })
    }

    Column {
        CenterAlignedTopAppBar(
            title = {
                // Status-Chips: Verbindung (ohne Zug-WLAN keiner — NoWifiScreen erklärt das selbst)
                // und, während eine Fahrt aufgezeichnet wird, der Aufzeichnungs-Chip daneben.
                BoxWithConstraints {
                    // Schmale Displays: Aufzeichnungs-Chip mit Kurzlabel, damit beide Chips passen
                    val compact = maxWidth < 190.dp
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (connectionState != ConnectionState.NO_TRAIN_WIFI) {
                            ConnectionStatusBadge(state = connectionState)
                        }
                        if (isRecording) {
                            RecordingChip(
                                compact = compact,
                                onSave = onSaveRecording,
                                onCancel = onCancelRecording
                            )
                        }
                    }
                }
            },
            navigationIcon = {
                when {
                    onNavigateBack != null -> IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }

                    isMockMode -> IconButton(onClick = onExitDemo) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.demo_end))
                    }

                    else -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 16.dp)
                    ) {
                        Text(
                            text = "ICE",
                            style = MaterialTheme.typography.headlineSmall,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFFCC0000)
                        )
                        Text(
                            text = "info",
                            style = MaterialTheme.typography.headlineSmall,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(Modifier.width(3.dp))
                        var holdProgress by remember { mutableFloatStateOf(0f) }
                        Image(
                            painter = painterResource(R.drawable.progressive_pride),
                            contentDescription = "Pride Flag",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 20.dp, height = 14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .graphicsLayer {
                                    alpha = if (prideFlagHidden) {
                                        holdProgress.coerceAtLeast(0.08f)
                                    } else {
                                        1f - holdProgress * 0.6f
                                    }
                                }
                                .pointerInput(prideFlagHidden) {
                                    detectTapGestures(
                                        onTap = { if (!prideFlagHidden) showPrideDialog = true },
                                        onPress = {
                                            val job = coroutineScope.launch {
                                                repeat(50) { i ->
                                                    holdProgress = (i + 1) / 50f
                                                    delay(100L)
                                                }
                                                val newHidden = !prideFlagHidden
                                                prideFlagHidden = newHidden
                                                SettingsManager.setPrideFlagHidden(context, newHidden)
                                                holdProgress = 0f
                                            }
                                            tryAwaitRelease()
                                            job.cancel()
                                            holdProgress = 0f
                                        }
                                    )
                                }
                        )
                    }
                }
            },
            actions = {
                var menuExpanded by remember { mutableStateOf(false) }

                if (hasData) {
                    IconButton(onClick = onToggleService) {
                        Icon(
                            imageVector = if (serviceRunning) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                            contentDescription = stringResource(R.string.notifications_cd)
                        )
                    }
                }
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu_cd))
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    if (hasData && onShareTrip != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share_trip_cd)) },
                            onClick = {
                                onShareTrip()
                                menuExpanded = false
                            },
                            leadingIcon = { Icon(Icons.Default.Share, null) }
                        )
                    }
                    if (!isMockMode) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.demo_mode)) },
                            onClick = {
                                onStartDemo()
                                menuExpanded = false
                            },
                            leadingIcon = { Icon(Icons.Default.PlayArrow, null) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.nav_journeys_menu)) },
                        onClick = {
                            onShowJourneys()
                            menuExpanded = false
                        },
                        leadingIcon = { Icon(Icons.Default.History, null) }
                    )
                    // Anschlüsse: wieder als Bottom-Tab, daher hier kein Menüeintrag mehr
                    // (Overlay-Mechanik in MainActivity bleibt für einfaches Zurückwechseln erhalten).
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_settings)) },
                        onClick = {
                            onShowSettings()
                            menuExpanded = false
                        },
                        leadingIcon = { Icon(Icons.Default.Settings, null) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_changelog)) },
                        onClick = {
                            onShowChangelog()
                            menuExpanded = false
                        },
                        leadingIcon = { Icon(Icons.Default.NewReleases, null) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_feedback)) },
                        onClick = {
                            openFeedback(context)
                            menuExpanded = false
                        },
                        leadingIcon = { Icon(Icons.Default.Feedback, null) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_info)) },
                        onClick = {
                            onShowInfo()
                            menuExpanded = false
                        },
                        leadingIcon = { Icon(Icons.Default.Info, null) }
                    )
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = barContainerColor,
                scrolledContainerColor = barContainerColor,
                titleContentColor = barContentColor,
                navigationIconContentColor = barContentColor,
                actionIconContentColor = barContentColor
            ),
            scrollBehavior = scrollBehavior
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (showScrollDivider) scrolledFraction else 0f)
        )
    } // Column
}

/** Aufzeichnungs-Chip im Header (pulsierender roter Punkt + Label); Tap öffnet Speichern/Abbrechen. */
@Composable
private fun RecordingChip(compact: Boolean, onSave: () -> Unit, onCancel: () -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    val alpha = rememberPulseAlpha(1200, "recordPulse")

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            icon = {
                Icon(
                    Icons.Default.StopCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.recording_cancel_confirm_title)) },
            text = { Text(stringResource(R.string.recording_cancel_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showCancelConfirm = false
                    onCancel()
                }) {
                    Text(
                        stringResource(R.string.recording_cancel_confirm_discard),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text(stringResource(R.string.recording_cancel_confirm_keep))
                }
            }
        )
    }

    Box {
        val cd = stringResource(R.string.recording_active_cd)
        StatusChip(
            label = stringResource(if (compact) R.string.recording_chip_short else R.string.recording_chip),
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            onClick = { menuExpanded = true },
            modifier = Modifier.semantics { contentDescription = cd }
        ) {
            StatusDot(MaterialTheme.colorScheme.error.copy(alpha = alpha))
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.recording_save_now)) },
                onClick = {
                    menuExpanded = false
                    onSave()
                },
                leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.recording_cancel)) },
                onClick = {
                    menuExpanded = false
                    showCancelConfirm = true
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.StopCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            )
        }
    }
}

/** Pulsierender Alpha-Wert für Status-Punkte. */
@Composable
private fun rememberPulseAlpha(durationMs: Int, label: String): Float {
    val transition = rememberInfiniteTransition(label = label)
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(durationMs), RepeatMode.Reverse),
        label = label
    )
    return alpha
}

@Composable
private fun StatusDot(color: Color) {
    Canvas(modifier = Modifier.size(10.dp)) { drawCircle(color = color) }
}

/**
 * Kompakter Status-Chip im Material-3-Expressive-Stil: volle Pill-Form, tonaler Container,
 * führendes Element (Punkt/Icon) und Label. Mit [onClick] antippbar.
 */
@Composable
private fun StatusChip(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leading: @Composable () -> Unit
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .heightIn(min = 32.dp)
                .padding(start = 10.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            leading()
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            modifier = modifier,
            content = content
        )
    } else {
        Surface(
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            modifier = modifier,
            content = content
        )
    }
}

@Composable
private fun ConnectionStatusBadge(state: ConnectionState) {
    when (state) {
        ConnectionState.LIVE -> {
            val alpha = rememberPulseAlpha(1200, "livePulse")
            StatusChip(
                label = "Live",
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) { StatusDot(LiveGreen.copy(alpha = alpha)) }
        }

        ConnectionState.DEMO -> {
            val alpha = rememberPulseAlpha(1400, "demoPulse")
            StatusChip(
                label = stringResource(R.string.status_demo),
                containerColor = DemoPurple.copy(alpha = 0.16f),
                contentColor = DemoPurple
            ) { StatusDot(DemoPurple.copy(alpha = alpha)) }
        }

        ConnectionState.RECONNECTING -> {
            val transition = rememberInfiniteTransition(label = "connection")
            val rotation by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    tween(1000, easing = LinearEasing),
                    RepeatMode.Restart
                ),
                label = "spin"
            )
            StatusChip(
                label = stringResource(R.string.status_reconnecting),
                containerColor = ReconnectOrange.copy(alpha = 0.16f),
                contentColor = ReconnectOrange
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp).rotate(rotation)
                )
            }
        }

        ConnectionState.NO_TRAIN_WIFI -> {}

        ConnectionState.API_UNREACHABLE -> {
            StatusChip(
                label = stringResource(R.string.status_api_unreachable),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private val LiveGreen = Color(0xFF4CAF50)
private val DemoPurple = Color(0xFFAB47BC)
private val ReconnectOrange = Color(0xFFFFA726)

@Composable
private fun PrideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
        },
        title = {
            Text(
                text = "Für Vielfalt und Toleranz, gegen Hass und Hetze",
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = "Diese App ist für alle Menschen - unabhängig von Herkunft, Identität oder wen sie lieben. Aber nicht für dich, wenn du damit ein Problem hast. Gute Reise!",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Slay ✨")
            }
        }
    )
}

@Composable
fun AppNavigationBar(
    currentRoute: String?,
    enabled: Boolean,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
        NavigationBar {
            navigationItems.forEach { screen ->
                val isSelected = currentRoute == screen.route
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { if (!isSelected) onNavigate(screen.route) },
                    enabled = enabled,
                    icon = {
                        Icon(
                            imageVector = screen.icon,
                            contentDescription = stringResource(screen.labelRes)
                        )
                    },
                    label = { Text(stringResource(screen.labelRes)) }
                )
            }
        }
    }
}
