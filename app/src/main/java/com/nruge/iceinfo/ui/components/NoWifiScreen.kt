// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTetheringError
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.nruge.iceinfo.R
import com.nruge.iceinfo.ui.theme.ICEInfoTheme

/**
 * Landing-Screen ohne Zug-WLAN (bzw. wenn das Bordportal nicht antwortet).
 * Aufbau: Expressive-Hero (Form + Titel) → Aktionen → Kontakt-Links.
 * Die Hauptaktion steht bewusst oben, damit sie ohne Scrollen sichtbar ist.
 */
@Composable
fun NoWifiScreen(
    modifier: Modifier = Modifier,
    /** Im Zug-WLAN, aber das Bordportal antwortet nicht (ConnectionState.API_UNREACHABLE). */
    apiUnreachable: Boolean = false,
    reducedMotion: Boolean = false,
    onMockMode: () -> Unit = {}
) {
    val context = LocalContext.current

    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        motionScheme = MotionScheme.expressive()
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(40.dp))

            WelcomeHero(apiUnreachable = apiUnreachable, reducedMotion = reducedMotion)

            Spacer(Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(
                    if (apiUnreachable) {
                        R.string.no_wifi_api_subtitle
                    } else {
                        R.string.welcome_subtitle
                    }
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Spacer(Modifier.height(32.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (apiUnreachable) {
                    WelcomeActionCard(
                        icon = Icons.Default.WifiTetheringError,
                        polygon = MaterialShapes.SoftBurst,
                        title = stringResource(R.string.no_wifi_api_title),
                        description = stringResource(R.string.no_wifi_api_desc),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        onClick = null
                    )
                    WelcomeActionCard(
                        icon = Icons.Default.PlayArrow,
                        polygon = MaterialShapes.Cookie4Sided,
                        title = stringResource(R.string.no_wifi_demo_title),
                        description = stringResource(R.string.welcome_demo_desc),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onMockMode
                    )
                } else {
                    WelcomeActionCard(
                        icon = Icons.Default.Wifi,
                        polygon = MaterialShapes.Cookie4Sided,
                        title = stringResource(R.string.welcome_connect_title),
                        description = stringResource(R.string.welcome_connect_desc),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                            // Kein manueller Retry nötig: bei Rückkehr in die App pollt
                            // MainViewModel.onForeground() sofort.
                        }
                    )
                }
            }

            Spacer(Modifier.height(40.dp))

            ContactLinks()

            Spacer(Modifier.height(32.dp))
        }
    }
}

/** Große, langsam rotierende Expressive-Form mit Zug-Symbol. */
@Composable
private fun WelcomeHero(apiUnreachable: Boolean, reducedMotion: Boolean) {
    val container = if (apiUnreachable) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val content = if (apiUnreachable) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val haloColor = if (apiUnreachable) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val shape = (if (apiUnreachable) MaterialShapes.SoftBurst else MaterialShapes.Cookie12Sided).toShape()
    val haloShape = MaterialShapes.Cookie9Sided.toShape()

    val transition = rememberInfiniteTransition(label = "welcomeHero")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing)),
        label = "rotation"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(2_400), RepeatMode.Reverse),
        label = "breathe"
    )
    val rot = if (reducedMotion) 0f else rotation
    val scale = if (reducedMotion) 1f else breathe

    Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
        // Halo: gegenläufig rotierende, transparente zweite Form
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = -rot * 0.6f
                    scaleX = scale
                    scaleY = scale
                }
                .clip(haloShape)
                .background(haloColor.copy(alpha = 0.12f))
        )
        Box(
            Modifier
                .size(136.dp)
                .graphicsLayer { rotationZ = rot }
                .clip(shape)
                .background(container)
        )
        Icon(
            imageVector = Icons.Default.Train,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(56.dp)
        )
    }
}

@Composable
private fun ContactLinks() {
    val context = LocalContext.current
    fun open(url: String) {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ContactButton(R.drawable.ic_bluesky, "BlueSky") { open("https://bsky.app/profile/nico-ruge.de") }
            ContactButton(R.drawable.ic_github, "GitHub") { open("https://github.com/NicoRuge/ICE-Info-Live") }
            ContactButton(R.drawable.ic_mail, "E-Mail") { open("mailto:iceinfo@nico-ruge.de") }
            ContactButton(R.drawable.ic_googleplay, "Google Play") {
                open("https://play.google.com/store/apps/details?id=com.nruge.iceinfo")
            }
        }

        Spacer(Modifier.height(20.dp))

        Image(
            painter = painterResource(id = R.drawable.buymeacoffee_button),
            contentDescription = "Buy Me a Coffee",
            modifier = Modifier
                .height(40.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable { open("https://www.buymeacoffee.com/nicoruge") }
        )
    }
}

@Composable
private fun ContactButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(52.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Icon(painter = painterResource(id = icon), contentDescription = label)
    }
}

@Composable
private fun WelcomeActionCard(
    icon: ImageVector,
    polygon: RoundedPolygon,
    title: String,
    description: String,
    containerColor: Color,
    contentColor: Color,
    onClick: (() -> Unit)?
) {
    val cardContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ShapeIcon(
                icon = icon,
                polygon = polygon,
                containerColor = contentColor.copy(alpha = 0.12f),
                contentColor = contentColor,
                size = 52.dp,
                iconSize = 26.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.78f)
                )
            }
            if (onClick != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(contentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = containerColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    val shape = MaterialTheme.shapes.extraLargeIncreased
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            contentColor = contentColor
        ) { cardContent() }
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            contentColor = contentColor
        ) { cardContent() }
    }
}

@Preview(name = "Willkommen", showBackground = true, heightDp = 800)
@Composable
private fun NoWifiScreenPreview() {
    ICEInfoTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            NoWifiScreen(reducedMotion = true)
        }
    }
}

@Preview(name = "Willkommen – Dark", showBackground = true, heightDp = 800)
@Composable
private fun NoWifiScreenDarkPreview() {
    ICEInfoTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            NoWifiScreen(reducedMotion = true)
        }
    }
}

@Preview(name = "Willkommen – Portal down", showBackground = true, heightDp = 900)
@Composable
private fun NoWifiScreenApiDownPreview() {
    ICEInfoTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            NoWifiScreen(apiUnreachable = true, reducedMotion = true)
        }
    }
}
