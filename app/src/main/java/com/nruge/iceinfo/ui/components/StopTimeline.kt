// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.TrainStatus
import com.nruge.iceinfo.model.TrainStop
import com.nruge.iceinfo.sampleTrainStatus
import com.nruge.iceinfo.ui.theme.ICEInfoTheme
import com.nruge.iceinfo.ui.theme.onSuccessContainer
import java.time.LocalTime
import kotlin.math.roundToInt

// ── Geometrie ───────────────────────────────────────────────────────────────
// Die Linie sitzt direkt rechts neben der breitesten Zeit-/Verspätungsspalte
// (dynamisch: brauchen die Zeiten mehr Platz, rückt die Linie nach rechts).
// Jede Zeile hat einen "Anker" (y-Mitte der Stationsnamen-Zeile). Zeiten,
// Verspätung und Stations-Marker sitzen alle auf diesem Anker — so fluchten
// sie auch dann, wenn unter dem Namen noch Gleis/Hinweise stehen.
private val DelayGap = 4.dp
private val LineColWidth = 32.dp
private val RowOuterPad = 4.dp // Abstand Zeile ↔ Highlight-Container
private val RowTopPad = 10.dp // Oberkante Zeile → Namenszeile
private val NameLineHeight = 28.dp
private val AnchorOffset = RowTopPad + NameLineHeight / 2
private val LineWidth = 6.dp
private val TrainMarkerSize = 32.dp

/**
 * Streckenverlauf im Stil von Verkehrs-Apps: durchgehende, dicke Linienführung
 * mit Halte-Markern, bereits gefahrener Abschnitt in Primärfarbe, kommender
 * Abschnitt abgeschwächt — und ein Zug-Marker (Expressive-Cookie-Shape), der
 * anhand der Streckenkilometer zwischen letztem und nächstem Halt sitzt.
 */
@Composable
fun StopTimeline(
    status: TrainStatus,
    modifier: Modifier = Modifier,
    showRelative: Boolean = false,
    referenceTime: LocalTime = LocalTime.now(),
    reducedMotion: Boolean = false
) {
    val stops = status.stops
    if (stops.isEmpty()) return

    val density = LocalDensity.current
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val cardColor = colors.surface

    val travelled = colors.primary
    // Deckend vorgemischt, damit überlappende Zeichnungen keine Alpha-Kanten bilden
    val pending = colors.primary.copy(alpha = 0.28f).compositeOver(cardColor)
    val cancelledColor = colors.error

    val anchorPx = with(density) { AnchorOffset.toPx() }

    // Zugposition als kontinuierlicher "Zeilenindex" (z.B. 1.9 = 90 % zwischen
    // Zeile 1 und 2) — so animiert der Marker auch über Halte hinweg weich.
    val (segStart, segEnd, fraction) = trainSegment(status)
    val targetPosition = segStart + (segEnd - segStart) * fraction
    val position by animateFloatAsState(
        targetValue = targetPosition,
        animationSpec = if (reducedMotion) snap() else motion.slowSpatialSpec(),
        label = "trainPosition"
    )

    // Anker-y jeder Zeile; wird beim Platzieren geschrieben und beim Zeichnen gelesen
    var anchors by remember { mutableStateOf(emptyList<Float>()) }
    var lineX by remember { mutableFloatStateOf(0f) }

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (anchors.size != stops.size) return@drawBehind
                val w = LineWidth.toPx()
                val top = anchors.first()
                val bottom = anchors.last()
                val trainY = anchorAt(anchors, position)
                // Kommender Abschnitt (komplett), darüber der gefahrene
                drawLine(pending, Offset(lineX, top), Offset(lineX, bottom), w, StrokeCap.Round)
                if (trainY > top) {
                    drawLine(travelled, Offset(lineX, top), Offset(lineX, trainY), w, StrokeCap.Round)
                }
                stops.forEachIndexed { i, stop ->
                    val passedByTrain = anchors[i] <= trainY + 0.5f
                    drawStopMarker(
                        center = Offset(lineX, anchors[i]),
                        stop = stop,
                        isTerminal = i == 0 || i == stops.lastIndex,
                        passed = passedByTrain && !stop.isNext,
                        lineColor = if (passedByTrain) travelled else colors.primary,
                        fill = cardColor,
                        cancelledColor = cancelledColor
                    )
                }
            },
        content = {
            // Drei Zellen je Halt — Zeiten, Verspätung, Info — damit die Spalten
            // über alle Zeilen hinweg einheitlich breit (= so breit wie nötig) sind.
            stops.forEach { StopTimesCell(it, showRelative, referenceTime) }
            stops.forEach { StopDelayCell(it) }
            stops.forEach { StopInfoCell(it) }
            TrainMarker(reducedMotion = reducedMotion)
        }
    ) { measurables, constraints ->
        val n = stops.size
        val maxW = constraints.maxWidth
        val sideConstraints = Constraints(maxWidth = (maxW * 0.45f).roundToInt())
        val times = measurables.subList(0, n).map { it.measure(sideConstraints) }
        val delays = measurables.subList(n, 2 * n).map { it.measure(sideConstraints) }
        val timesW = times.maxOf { it.width }
        val delayW = delays.maxOf { it.width }
        val lineColPx = LineColWidth.roundToPx()
        val infoX = timesW + delayW + lineColPx
        val infoConstraints = Constraints.fixedWidth((maxW - infoX).coerceAtLeast(0))
        val infos = measurables.subList(2 * n, 3 * n).map { it.measure(infoConstraints) }
        val marker = measurables.last().measure(Constraints())

        val rowHeights = List(n) { maxOf(times[it].height, delays[it].height, infos[it].height) }
        val tops = rowHeights.runningFold(0) { acc, h -> acc + h }
        val newAnchors = List(n) { tops[it] + anchorPx }
        val newLineX = timesW + delayW + lineColPx / 2f

        layout(maxW, tops.last()) {
            anchors = newAnchors
            lineX = newLineX
            for (i in 0 until n) {
                // Zeiten rechtsbündig an die Verspätungsspalte, Verspätung linksbündig
                times[i].place(timesW - times[i].width, tops[i])
                delays[i].place(timesW, tops[i])
                infos[i].place(infoX, tops[i])
            }
            val trainY = anchorAt(newAnchors, position)
            marker.place(
                (newLineX - marker.width / 2f).roundToInt(),
                (trainY - marker.height / 2f).roundToInt()
            )
        }
    }
}

/** y-Position für einen kontinuierlichen Zeilenindex (lineare Interpolation). */
private fun anchorAt(anchors: List<Float>, position: Float): Float {
    if (anchors.isEmpty()) return 0f
    val i = position.toInt().coerceIn(0, anchors.lastIndex)
    val j = (i + 1).coerceAtMost(anchors.lastIndex)
    val t = (position - i).coerceIn(0f, 1f)
    return anchors[i] + (anchors[j] - anchors[i]) * t
}

/**
 * Bestimmt den Abschnitt (Zeilenindex von/bis), auf dem der Zug gerade ist,
 * und den Anteil (0..1) darauf — bevorzugt über Streckenkilometer.
 */
private fun trainSegment(status: TrainStatus): Triple<Int, Int, Float> {
    val stops = status.stops
    val lastPassed = stops.indexOfLast { it.passed }
    if (lastPassed < 0) return Triple(0, 0, 0f) // noch nicht abgefahren
    if (lastPassed >= stops.lastIndex) return Triple(stops.lastIndex, stops.lastIndex, 0f)

    val from = stops[lastPassed]
    val to = stops[lastPassed + 1]
    val span = to.distanceFromStart - from.distanceFromStart
    val fraction = when {
        span > 0 && status.actualPosition > 0 ->
            (status.actualPosition - from.distanceFromStart).toFloat() / span

        status.distanceLastToNext > 0 ->
            1f - status.distanceToNext.toFloat() / status.distanceLastToNext

        else -> 0.5f
    }.coerceIn(0f, 1f)
    return Triple(lastPassed, lastPassed + 1, fraction)
}

private fun DrawScope.drawStopMarker(
    center: Offset,
    stop: TrainStop,
    isTerminal: Boolean,
    passed: Boolean,
    lineColor: Color,
    fill: Color,
    cancelledColor: Color
) {
    when {
        stop.isCancelled -> {
            val r = 7.dp.toPx()
            drawCircle(fill, r, center)
            drawCircle(cancelledColor, r, center, style = Stroke(2.5.dp.toPx()))
            val d = 3.dp.toPx()
            val s = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(cancelledColor, center + Offset(-d, -d), center + Offset(d, d), s.width, StrokeCap.Round)
            drawLine(cancelledColor, center + Offset(-d, d), center + Offset(d, -d), s.width, StrokeCap.Round)
        }

        stop.isNext -> {
            // Zielscheibe: hebt den nächsten Halt hervor
            val r = 10.dp.toPx()
            drawCircle(fill, r, center)
            drawCircle(lineColor, r, center, style = Stroke(4.dp.toPx()))
            drawCircle(lineColor, 3.5.dp.toPx(), center)
        }

        passed -> {
            // Klassischer "weißer Punkt in der Linie"
            val r = if (isTerminal) 5.dp.toPx() else 3.dp.toPx()
            if (isTerminal) drawCircle(lineColor, 9.dp.toPx(), center)
            drawCircle(fill, r, center)
        }

        else -> {
            val r = if (isTerminal) 9.dp.toPx() else 7.dp.toPx()
            val stroke = if (isTerminal) 4.dp.toPx() else 3.dp.toPx()
            drawCircle(fill, r, center)
            drawCircle(lineColor, r, center, style = Stroke(stroke))
        }
    }
}

@Composable
private fun TrainMarker(reducedMotion: Boolean, modifier: Modifier = Modifier) {
    val shape = MaterialShapes.Cookie9Sided.toShape()
    val primary = MaterialTheme.colorScheme.primary

    // Sanft pulsierender Halo + langsam rotierende Cookie-Form (Expressive)
    val transition = rememberInfiniteTransition(label = "trainMarker")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else 360f,
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing)),
        label = "rotation"
    )

    Box(modifier = modifier.size(TrainMarkerSize), contentAlignment = Alignment.Center) {
        if (!reducedMotion) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val s = 1f + pulse * 0.7f
                        scaleX = s
                        scaleY = s
                        alpha = (1f - pulse) * 0.35f
                    }
                    .clip(shape)
                    .background(primary)
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(shape)
                .background(primary)
        )
        Icon(
            imageVector = Icons.Default.Train,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun StopTimesCell(stop: TrainStop, showRelative: Boolean, referenceTime: LocalTime) {
    val times = buildList {
        if (stop.scheduledArrival.isNotEmpty()) {
            add(Triple(stop.scheduledArrival, stop.actualArrival, stop.delayMinutes))
        }
        if (stop.scheduledDeparture.isNotEmpty()) {
            add(Triple(stop.scheduledDeparture, stop.actualDeparture, stop.departureDelayMinutes))
        }
    }
    // Ankunft auf dem Anker, Abfahrt darunter
    Column(
        modifier = Modifier.padding(top = RowTopPad),
        horizontalAlignment = Alignment.End
    ) {
        times.forEachIndexed { i, (scheduled, actual, delay) ->
            val content = @Composable {
                StopTimePair(
                    scheduled = scheduled,
                    actual = actual,
                    delay = delay,
                    isPassed = stop.passed,
                    isNext = stop.isNext,
                    isCancelled = stop.isCancelled,
                    showRelative = showRelative,
                    referenceTime = referenceTime
                )
            }
            if (i == 0) {
                Box(Modifier.height(NameLineHeight), contentAlignment = Alignment.CenterEnd) { content() }
            } else {
                content()
            }
        }
    }
}

/** Verspätung (nur für kommende Halte); leer → 0 Breite. */
@Composable
private fun StopDelayCell(stop: TrainStop) {
    val show = !stop.passed && !stop.isCancelled
    val arrDelay = stop.delayMinutes.takeIf { show && stop.scheduledArrival.isNotEmpty() && it != 0 }
    val depDelay = stop.departureDelayMinutes.takeIf {
        show && stop.scheduledDeparture.isNotEmpty() && it != 0 && it != stop.delayMinutes
    }
    if (arrDelay == null && depDelay == null) {
        Box(Modifier)
        return
    }
    Column(
        modifier = Modifier.padding(start = DelayGap, top = RowTopPad),
        horizontalAlignment = Alignment.Start
    ) {
        Box(Modifier.height(NameLineHeight), contentAlignment = Alignment.CenterStart) {
            StopDelayLabel(arrDelay ?: depDelay!!)
        }
        if (arrDelay != null && depDelay != null) StopDelayLabel(depDelay)
    }
}

@Composable
private fun StopInfoCell(stop: TrainStop) {
    val isPassed = stop.passed
    val isNext = stop.isNext
    val isCancelled = stop.isCancelled
    val colors = MaterialTheme.colorScheme
    val dim = if (isPassed) 0.5f else 1f

    val nameColor = when {
        isCancelled -> colors.error.copy(alpha = 0.75f)
        isPassed -> colors.onSurface.copy(alpha = 0.45f)
        isNext -> colors.onPrimaryContainer
        else -> colors.onSurface
    }

    // Stationsinfo — nächster Halt bekommt einen Expressive-Container
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = RowOuterPad)
            .clip(MaterialTheme.shapes.large)
            .background(if (isNext) colors.primaryContainer else Color.Transparent)
            .padding(start = 12.dp, end = 8.dp, top = RowTopPad - RowOuterPad, bottom = 8.dp)
    ) {
        Box(Modifier.heightIn(min = NameLineHeight), contentAlignment = Alignment.CenterStart) {
            Text(
                text = stop.name,
                color = nameColor,
                style = if (isNext) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = when {
                    isNext -> FontWeight.Bold
                    isPassed -> FontWeight.Normal
                    else -> FontWeight.Medium
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None
            )
        }
        if (isCancelled) {
            StopHint(Icons.Default.Cancel, stringResource(R.string.stop_cancelled), colors.error.copy(alpha = 0.75f))
        }
        if (!isCancelled && stop.track.isNotEmpty()) {
            TrackLabel(
                text = stringResource(R.string.track_full, stop.track),
                changed = stop.trackChanged,
                style = MaterialTheme.typography.bodySmall
            ) {
                Text(
                    text = stringResource(R.string.track_full, stop.track),
                    color = (if (isNext) colors.onPrimaryContainer else colors.onSurfaceVariant).copy(alpha = dim),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (stop.isAdditional) {
            StopHint(Icons.Default.AddCircle, stringResource(R.string.stop_additional), onSuccessContainer().copy(alpha = dim))
        }
        if (!isCancelled && stop.directionChange) {
            StopHint(Icons.Default.UTurnLeft, stringResource(R.string.stop_direction_change), colors.primary.copy(alpha = dim))
        }
    }
}

@Composable
private fun StopHint(icon: ImageVector, text: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp), tint = color)
        Text(text = text, color = color, style = MaterialTheme.typography.bodySmall)
    }
}

// ── Previews ────────────────────────────────────────────────────────────────

@Composable
private fun StopTimelinePreviewFrame(status: TrainStatus, dark: Boolean = false) {
    ICEInfoTheme(darkTheme = dark) {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            motionScheme = MotionScheme.expressive()
        ) {
            Box(
                Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(16.dp)
            ) {
                AppCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLargeIncreased) {
                    StopTimeline(
                        status = status,
                        referenceTime = LocalTime.of(8, 30),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Preview(name = "Streckenverlauf", showBackground = true, widthDp = 400, heightDp = 1000)
@Composable
private fun StopTimelinePreview() {
    StopTimelinePreviewFrame(sampleTrainStatus)
}

@Preview(
    name = "Streckenverlauf – Dark",
    showBackground = true,
    widthDp = 400,
    heightDp = 1000,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun StopTimelineDarkPreview() {
    StopTimelinePreviewFrame(sampleTrainStatus, dark = true)
}
