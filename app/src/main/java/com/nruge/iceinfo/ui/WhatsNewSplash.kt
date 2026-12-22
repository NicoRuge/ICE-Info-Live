// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.nruge.iceinfo.R
import com.nruge.iceinfo.ui.components.segmentShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** „v7“ für 7.0, „v7.1“ für 7.1 — die große Zahl im Splash. */
private fun shortVersion(version: String): String {
    val parts = version.split('.')
    val major = parts.firstOrNull().orEmpty()
    val minor = parts.getOrNull(1)?.takeIf { it != "0" }
    return "v" + if (minor != null) "$major.$minor" else major
}

/**
 * Vollbild-„Was ist neu“-Splash im Material-3-Expressive-Stil. Wird beim ersten Start
 * nach einem Update gezeigt (Trigger in MainActivity über lastSeenVersion).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    val entry = changelog.first()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            motionScheme = MotionScheme.expressive()
        ) {
            // Eigenes Dialog-Fenster: Statusleisten-Icons passend zum Hintergrund einfärben.
            val view = LocalView.current
            val lightBackground = MaterialTheme.colorScheme.surfaceContainer.luminance() > 0.5f
            SideEffect {
                (view.parent as? DialogWindowProvider)?.window?.let { window ->
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = lightBackground
                        isAppearanceLightNavigationBars = lightBackground
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 24.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item(key = "hero") {
                            Column(modifier = Modifier.statusBarsPadding()) {
                                VersionHero(entry.version)
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                        if (entry.newFeatures.isNotEmpty()) {
                            item(key = "features_label") {
                                GroupLabel(stringResource(R.string.changelog_new_features))
                            }
                            itemsIndexed(entry.newFeatures) { i, text ->
                                ChangeSegment(
                                    text = text,
                                    icon = Icons.Default.AutoAwesome,
                                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                    iconContent = MaterialTheme.colorScheme.onPrimaryContainer,
                                    index = i,
                                    count = entry.newFeatures.size
                                )
                            }
                        }
                        if (entry.fixes.isNotEmpty()) {
                            item(key = "fixes_label") {
                                Spacer(Modifier.height(16.dp))
                                GroupLabel(stringResource(R.string.changelog_fixes))
                            }
                            itemsIndexed(entry.fixes) { i, text ->
                                ChangeSegment(
                                    text = text,
                                    icon = Icons.Default.BugReport,
                                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconContent = MaterialTheme.colorScheme.onTertiaryContainer,
                                    index = i,
                                    count = entry.fixes.size
                                )
                            }
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .height(56.dp)
                    ) {
                        Text(
                            stringResource(R.string.whats_new_continue),
                            style = MaterialTheme.typography.titleMediumEmphasized
                        )
                    }
                }
            }
        }
    }
}

/** Großes „v7“ auf einer langsam drehenden Cookie-Form, springt beim Öffnen hinein. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VersionHero(version: String) {
    val motion = MaterialTheme.motionScheme
    val scale = remember { Animatable(0.4f) }
    val textScale = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, motion.slowSpatialSpec()) }
        delay(120)
        textScale.animateTo(1f, motion.slowSpatialSpec())
    }
    val rotation by rememberInfiniteTransition(label = "heroSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
        label = "heroRotation"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(260.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        rotationZ = rotation
                    }
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(MaterialTheme.colorScheme.primaryContainer)
            )
            Text(
                text = shortVersion(version),
                fontSize = 112.sp,
                lineHeight = 112.sp,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.displayLargeEmphasized,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.graphicsLayer {
                    scaleX = textScale.value
                    scaleY = textScale.value
                }
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.whats_new_title, version),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
    )
}

@Composable
private fun ChangeSegment(
    text: String,
    icon: ImageVector,
    iconContainer: Color,
    iconContent: Color,
    index: Int,
    count: Int
) {
    Surface(
        shape = segmentShape(index, count),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(MaterialShapes.Cookie4Sided.toShape())
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconContent, modifier = Modifier.size(20.dp))
            }
            AnnotatedChangelogText(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
