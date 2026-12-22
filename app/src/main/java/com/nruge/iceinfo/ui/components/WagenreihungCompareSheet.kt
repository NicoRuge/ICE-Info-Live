// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nruge.iceinfo.PlannedCoachSequence
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.Coach
import com.nruge.iceinfo.util.diffCoachSequences
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Bottom Sheet: heutige Ist-Reihung gegenüber der Planreihung, plus Liste der Unterschiede. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WagenreihungCompareSheet(
    actual: List<Coach>,
    planned: PlannedCoachSequence,
    stopName: String,
    selectedCoach: Int?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Header ────────────────────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.coach_compare_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (stopName.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.home_coach_map_subtitle, stopName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalIconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                }
            }

            // ── Ist ───────────────────────────────────────────────────────
            SequenceSection(title = stringResource(R.string.coach_compare_actual)) {
                CoachTrainRow(coaches = actual, selectedCoach = selectedCoach)
            }

            // ── Plan ──────────────────────────────────────────────────────
            when (planned) {
                is PlannedCoachSequence.Loaded -> {
                    val dateText = remember(planned.dateMs) {
                        DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.getDefault())
                            .withZone(ZoneId.of("Europe/Berlin"))
                            .format(Instant.ofEpochMilli(planned.dateMs))
                    }
                    SequenceSection(
                        title = stringResource(R.string.coach_compare_planned),
                        subtitle = stringResource(R.string.coach_compare_planned_source, dateText)
                    ) {
                        CoachTrainRow(coaches = planned.coaches, selectedCoach = selectedCoach)
                    }
                    DifferencesList(planned = planned.coaches, actual = actual, selectedCoach = selectedCoach)
                }

                PlannedCoachSequence.NotFound -> SequenceSection(
                    title = stringResource(R.string.coach_compare_planned)
                ) {
                    Text(
                        text = stringResource(R.string.coach_compare_not_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                PlannedCoachSequence.Idle, PlannedCoachSequence.Loading -> SequenceSection(
                    title = stringResource(R.string.coach_compare_planned)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.coach_compare_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ── Hinweis zur Datenquelle ───────────────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.coach_compare_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SequenceSection(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        content()
    }
}

@Composable
private fun DifferencesList(planned: List<Coach>, actual: List<Coach>, selectedCoach: Int?) {
    val diff = remember(planned, actual, selectedCoach) { diffCoachSequences(planned, actual, selectedCoach) }

    val lines = buildList {
        if (diff.selectedMissing && selectedCoach != null) {
            add(stringResource(R.string.coach_compare_your_coach_missing, selectedCoach))
        }
        diff.selectedSectorChange?.let { (plan, now) ->
            if (selectedCoach != null) {
                add(stringResource(R.string.coach_compare_your_coach_sector, selectedCoach, now, plan))
            }
        }
        if (diff.reversed) add(stringResource(R.string.coach_compare_reversed))
        if (diff.reordered) add(stringResource(R.string.coach_compare_reordered))
        if (diff.missing.isNotEmpty()) {
            add(stringResource(R.string.coach_compare_missing, diff.missing.joinToString(", ")))
        }
        if (diff.additional.isNotEmpty()) {
            add(stringResource(R.string.coach_compare_additional, diff.additional.joinToString(", ")))
        }
        if (isEmpty()) add(stringResource(R.string.coach_compare_no_visible))
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.coach_compare_changes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            lines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}
