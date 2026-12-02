package com.nruge.iceinfo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.TrainStatus
import com.nruge.iceinfo.sampleTrainStatus
import com.nruge.iceinfo.ui.theme.ICEInfoTheme
import com.nruge.iceinfo.ui.theme.LocalDarkTheme
import com.nruge.iceinfo.util.IceUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Fallback-Skala für den Geschwindigkeitsbalken, wenn die Baureihe unbekannt ist. */
private const val DEFAULT_VMAX_KMH = 300

/**
 * Hero-Karte der Home-Seite im Material-3-Expressive-Stil: optional fahrender Zug
 * auf Schienen (Einstellung, Standard aus), darunter Zugname/Baureihe und die
 * Live-Geschwindigkeit als große Zahl mit Tacho-Halbkreis (Anteil an Vmax).
 * Tippen auf die Geschwindigkeit kopiert die Share-Karte in die Zwischenablage.
 */
@Composable
fun TrainHeader(
    status: TrainStatus,
    reducedMotion: Boolean = false,
    showTrainAnimation: Boolean = false
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(300f) }
    var trackOffset by remember { mutableFloatStateOf(0f) }
    val currentStatus by rememberUpdatedState(status)

    LaunchedEffect(reducedMotion, showTrainAnimation) {
        // Frame-Schleife nur, wenn die Schienen überhaupt sichtbar sind
        if (reducedMotion || !showTrainAnimation) {
            trackOffset = 0f
            return@LaunchedEffect
        }
        var lastTime = withFrameNanos { it }
        while (true) {
            withFrameNanos { time ->
                val dt = (time - lastTime) / 1_000_000_000f
                lastTime = time

                val speed = currentStatus.speed
                if (speed > 0) {
                    val trackWidthDp = trackWidthPx / density.density
                    val velocity = (trackWidthDp * speed) / 300f
                    trackOffset -= dt * velocity

                    if (trackOffset <= -trackWidthDp) {
                        trackOffset += trackWidthDp
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 5.dp)) {
        // ── Schienen + Zug (optional, Einstellungen) ────────────────────
        if (showTrainAnimation) Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .graphicsLayer { clip = false }
        ) {
            Row(
                modifier = Modifier
                    .height(50.dp)
                    .wrapContentWidth(unbounded = true, align = Alignment.Start)
                    .align(Alignment.TopStart)
                    .offset { IntOffset((trackOffset - 17f).dp.roundToPx(), 0) }
                    .zIndex(1f)
                    .onGloballyPositioned { coords ->
                        trackWidthPx = coords.size.width / 5f
                    }
            ) {
                repeat(5) {
                    Image(
                        painter = painterResource(id = R.drawable.traintracks),
                        contentDescription = null,
                        contentScale = ContentScale.FillHeight,
                        modifier = Modifier
                            .height(50.dp)
                            .wrapContentWidth(unbounded = true)
                    )
                }
            }

            Image(
                painter = painterResource(id = IceUtils.getIceDrawable(status.tzn)),
                contentDescription = null,
                alignment = Alignment.CenterStart,
                contentScale = ContentScale.FillHeight,
                modifier = Modifier
                    .height(44.dp)
                    .wrapContentWidth(unbounded = true, align = Alignment.Start)
                    .align(Alignment.TopStart)
                    .offset(x = (-150).dp, y = 4.dp)
                    .zIndex(2f)
                    .graphicsLayer { clip = false }
            )
        }

        // ── Hero-Karte ──────────────────────────────────────────────────
        val isRainbowIce = IceUtils.getSpecialName(status.tzn)
            ?.name?.contains("Regenbogen", ignoreCase = true) == true
        val seriesLabel = IceUtils.getIceClassFromSeries(status.series, status.tzn)
        val vmax = IceUtils.getIceVmax(status.series, status.tzn)
        val specialName = IceUtils.getSpecialName(status.tzn)
        val tzName = IceUtils.getTzName(status.tzn)
        val baseLabel = listOfNotNull(
            seriesLabel.ifEmpty { null },
            tzName?.let { "„${it.name}“" }
        ).joinToString(" ")
        val hasDetails = vmax != null || specialName != null
        var expanded by remember { mutableStateOf(false) }

        val onContainer = MaterialTheme.colorScheme.onPrimaryContainer

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLargeIncreased,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = onContainer
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isRainbowIce) Modifier.drawBehind { drawRainbowStripes() } else Modifier)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Zugname + Baureihe
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${status.trainType} ${status.trainNumber}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (baseLabel.isNotEmpty()) {
                        val arrowRotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = motion.fastSpatialSpec(),
                            label = "seriesArrow"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f))
                                .clickable(enabled = hasDetails) { expanded = !expanded }
                                .padding(start = 12.dp, end = if (hasDetails) 6.dp else 12.dp, top = 6.dp, bottom = 6.dp)
                        ) {
                            Text(
                                text = baseLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = onContainer,
                                maxLines = 1
                            )
                            if (hasDetails) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = onContainer,
                                    modifier = Modifier
                                        .padding(start = 2.dp)
                                        .size(18.dp)
                                        .rotate(arrowRotation)
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                ) {
                    val details = buildList {
                        if (specialName != null) add(specialName.name)
                        if (vmax != null) add(stringResource(R.string.home_speed_vmax, vmax))
                    }.joinToString(" · ")
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = onContainer.copy(alpha = 0.7f)
                    )
                }

                SpeedDisplay(
                    status = status,
                    vmax = vmax ?: DEFAULT_VMAX_KMH,
                    reducedMotion = reducedMotion,
                    onTap = { isDark ->
                        coroutineScope.launch(Dispatchers.IO) {
                            copySpeedCardToClipboard(context, status, isDark)
                        }
                    }
                )
            }
        }
    }
}

/** Große Geschwindigkeitsanzeige + Tacho-Halbkreis (Anteil an Vmax). */
@Composable
private fun SpeedDisplay(
    status: TrainStatus,
    vmax: Int,
    reducedMotion: Boolean,
    onTap: (isDark: Boolean) -> Unit
) {
    val motion = MaterialTheme.motionScheme
    val isDark = LocalDarkTheme.current
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer

    // Zahl "zählt" zum neuen Wert hoch/runter statt zu springen
    val animatedSpeed by animateFloatAsState(
        targetValue = status.speed.toFloat(),
        animationSpec = if (reducedMotion) snap() else motion.slowEffectsSpec(),
        label = "speed"
    )
    val progress = (animatedSpeed / vmax).coerceIn(0f, 1f)

    // Expressives Feedback beim Tippen: kurzes Eindrücken mit Feder-Rückschwung
    val pressScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val spatial = motion.fastSpatialSpec<Float>()

    Row(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .graphicsLayer {
                    scaleX = pressScale.value
                    scaleY = pressScale.value
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 1f)
                }
                .pointerInput(Unit) {
                    detectTapGestures {
                        onTap(isDark)
                        scope.launch {
                            pressScale.snapTo(0.92f)
                            pressScale.animateTo(1f, spatial)
                        }
                    }
                }
        ) {
            Text(
                text = animatedSpeed.toInt().toString(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 72.sp,
                    lineHeight = 72.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.alignByBaseline()
            )
            Text(
                text = stringResource(R.string.home_speed_unit),
                style = MaterialTheme.typography.titleLarge,
                color = onContainer,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .alignByBaseline()
            )
        }
        Spacer(Modifier.weight(1f))
        SpeedGauge(
            progress = progress,
            vmax = vmax,
            standing = status.speed == 0,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
    }
}

/**
 * Kompakter Tacho rechts neben der Geschwindigkeit: Halbkreis-Skala mit Füllbogen
 * und einer Nadel, die mit der (animiert hoch-/runterzählenden) Geschwindigkeit
 * von 0 (links) bis Vmax (rechts) dreht.
 */
@Composable
private fun SpeedGauge(
    progress: Float,
    vmax: Int,
    standing: Boolean,
    modifier: Modifier = Modifier
) {
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val arcColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f)
    val needleColor = MaterialTheme.colorScheme.onPrimaryContainer
    val strokeWidth = 6.dp
    val hubRadius = 5.dp

    Column(
        modifier = modifier.width(96.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp + hubRadius)
        ) {
            val sw = strokeWidth.toPx()
            val stroke = Stroke(width = sw, cap = StrokeCap.Round)
            // Kreismittelpunkt auf 48 dp, darunter Platz für die Nabe
            val radius = size.width / 2 - sw / 2
            val center = Offset(size.width / 2, sw / 2 + radius)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)

            drawArc(trackColor, 180f, 180f, false, arcTopLeft, arcSize, style = stroke)
            if (progress > 0f) {
                drawArc(arcColor, 180f, 180f * progress, false, arcTopLeft, arcSize, style = stroke)
            }

            // Nadel: 0 → 180° (links), Vmax → 360° (rechts)
            val angle = Math.PI.toFloat() * (1f + progress)
            val needleLength = radius - sw * 1.5f
            val tip = Offset(
                center.x + needleLength * kotlin.math.cos(angle),
                center.y + needleLength * kotlin.math.sin(angle)
            )
            drawLine(
                color = needleColor,
                start = center,
                end = tip,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(needleColor, radius = hubRadius.toPx(), center = center)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "0",
                style = MaterialTheme.typography.labelSmall,
                color = onContainer.copy(alpha = 0.6f)
            )
            Spacer(Modifier.weight(1f))
            if (standing) {
                Text(
                    text = stringResource(R.string.home_speed_standing),
                    style = MaterialTheme.typography.labelSmall,
                    color = onContainer.copy(alpha = 0.7f)
                )
                Spacer(Modifier.weight(1f))
            }
            Text(
                text = vmax.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = onContainer.copy(alpha = 0.6f)
            )
        }
    }
}

/** Schräge Pride-Streifen analog zur Sonderlackierung des Regenbogen-ICE (Tz 304). */
private fun DrawScope.drawRainbowStripes() {
    val colors = listOf(
        Color(0xFFE40303), // Rot
        Color(0xFFFF8C00), // Orange
        Color(0xFFFFED00), // Gelb
        Color(0xFF008026), // Grün
        Color(0xFF004DFF), // Blau
        Color(0xFF750787)  // Violett
    )
    val stroke = 20.dp.toPx()
    val slant = size.height * 0.4f
    // Horizontaler Versatz, bei dem sich die schrägen Linien gerade berühren
    val lineHeight = size.height + 2 * stroke
    val dx = stroke * kotlin.math.hypot(lineHeight, slant) / lineHeight
    colors.forEachIndexed { i, color ->
        val x = size.width * 0.01f + i * dx
        drawLine(
            color = color,
            start = Offset(x + slant, -stroke),
            end = Offset(x, size.height + stroke),
            strokeWidth = stroke,
            alpha = 0.35f
        )
    }
}

// ── Previews (Android Studio) ───────────────────────────────────────────
// Hinweis: ICEInfoTheme nutzt Dynamic Color → im Preview Wallpaper-Farben
// über das „Wallpaper“-Dropdown im Preview-Fenster wechselbar.

@Composable
private fun TrainHeaderPreviewFrame(status: TrainStatus, dark: Boolean = false) {
    ICEInfoTheme(darkTheme = dark) {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            motionScheme = MotionScheme.expressive()
        ) {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(16.dp)
            ) {
                TrainHeader(status = status, showTrainAnimation = true)
            }
        }
    }
}

@Preview(name = "Hauptkarte – fährt", showBackground = true, widthDp = 400)
@Composable
private fun TrainHeaderPreview() {
    TrainHeaderPreviewFrame(sampleTrainStatus)
}

@Preview(name = "Hauptkarte – Vollgas", showBackground = true, widthDp = 400)
@Composable
private fun TrainHeaderFastPreview() {
    TrainHeaderPreviewFrame(sampleTrainStatus.copy(speed = 298))
}

@Preview(name = "Hauptkarte – steht", showBackground = true, widthDp = 400)
@Composable
private fun TrainHeaderStandingPreview() {
    TrainHeaderPreviewFrame(sampleTrainStatus.copy(speed = 0))
}

@Preview(
    name = "Hauptkarte – Dark",
    showBackground = true,
    widthDp = 400,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun TrainHeaderDarkPreview() {
    TrainHeaderPreviewFrame(sampleTrainStatus, dark = true)
}
