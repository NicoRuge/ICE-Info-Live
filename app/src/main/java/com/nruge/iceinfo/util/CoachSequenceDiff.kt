// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.util

import com.nruge.iceinfo.model.Coach

/** Unterschiede zwischen Plan- und Ist-Wagenreihung (beide in Bahnsteig-Reihenfolge). */
data class CoachSequenceDiff(
    /** Planmäßige Wagennummern, die heute fehlen. */
    val missing: List<Int>,
    /** Heute zusätzlich laufende Wagennummern. */
    val additional: List<Int>,
    /** Gemeinsame Wagen laufen in exakt umgekehrter Reihenfolge. */
    val reversed: Boolean,
    /** Gemeinsame Wagen laufen in anderer (nicht bloß umgekehrter) Reihenfolge. */
    val reordered: Boolean,
    /** Sektor des gewählten Wagens laut Plan → heute; `null` wenn unverändert/unbekannt. */
    val selectedSectorChange: Pair<String, String>?,
    /** Gewählter Wagen war geplant, fährt heute aber nicht mit. */
    val selectedMissing: Boolean
) {
    val hasVisibleChanges: Boolean
        get() = missing.isNotEmpty() || additional.isNotEmpty() || reversed || reordered ||
            selectedSectorChange != null
}

/** Wagennummer 0 = unbekannt/ohne Nummer (z.B. Triebkopf) — für den Vergleich ignoriert. */
fun diffCoachSequences(planned: List<Coach>, actual: List<Coach>, selectedCoach: Int?): CoachSequenceDiff {
    val planNums = planned.map { it.coachNumber }.filter { it != 0 }
    val actualNums = actual.map { it.coachNumber }.filter { it != 0 }
    val planSet = planNums.toSet()
    val actualSet = actualNums.toSet()

    val commonPlan = planNums.filter { it in actualSet }.distinct()
    val commonActual = actualNums.filter { it in planSet }.distinct()
    val reversed = commonPlan.size >= 2 && commonActual == commonPlan.reversed()
    val reordered = !reversed && commonActual != commonPlan

    val sectorChange = selectedCoach?.takeIf { it != 0 }?.let { nr ->
        val planSector = planned.firstOrNull { it.coachNumber == nr }?.sector.orEmpty()
        val actualSector = actual.firstOrNull { it.coachNumber == nr }?.sector.orEmpty()
        if (planSector.isNotBlank() && actualSector.isNotBlank() && planSector != actualSector) {
            planSector to actualSector
        } else {
            null
        }
    }

    return CoachSequenceDiff(
        missing = planNums.filter { it !in actualSet }.distinct().sorted(),
        additional = actualNums.filter { it !in planSet }.distinct().sorted(),
        reversed = reversed,
        reordered = reordered,
        selectedSectorChange = sectorChange,
        selectedMissing = selectedCoach != null && selectedCoach in planSet && selectedCoach !in actualSet
    )
}
