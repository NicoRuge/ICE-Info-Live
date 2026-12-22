// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo

import com.nruge.iceinfo.model.Coach
import com.nruge.iceinfo.util.diffCoachSequences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachSequenceDiffTest {

    private fun seq(vararg wagons: Pair<Int, String>) = wagons.map { (nr, sector) -> Coach(coachNumber = nr, sector = sector) }

    // Echtes Beispiel ICE 1626 Frankfurt Hbf: Plan 21→28, heute umgekehrt
    @Test
    fun reversedOrderAndSectorOfSelectedCoach() {
        val plan = seq(21 to "C", 22 to "C", 23 to "C", 24 to "B", 26 to "B", 27 to "A", 28 to "A")
        val actual = seq(28 to "C", 27 to "C", 26 to "C", 24 to "B", 23 to "B", 22 to "A", 21 to "A")
        val diff = diffCoachSequences(plan, actual, selectedCoach = 21)
        assertTrue(diff.reversed)
        assertFalse(diff.reordered)
        assertEquals("C" to "A", diff.selectedSectorChange)
        assertTrue(diff.missing.isEmpty())
        assertTrue(diff.additional.isEmpty())
    }

    @Test
    fun missingAndAdditionalCoaches() {
        val plan = seq(1 to "A", 2 to "A", 8 to "B", 9 to "C")
        val actual = seq(1 to "A", 2 to "A", 9 to "C", 15 to "C")
        val diff = diffCoachSequences(plan, actual, selectedCoach = 8)
        assertEquals(listOf(8), diff.missing)
        assertEquals(listOf(15), diff.additional)
        assertTrue(diff.selectedMissing)
        assertFalse(diff.reversed)
        assertFalse(diff.reordered)
    }

    @Test
    fun identicalSequenceHasNoVisibleChanges() {
        val plan = seq(0 to "A", 21 to "A", 22 to "B")
        val diff = diffCoachSequences(plan, plan, selectedCoach = null)
        assertFalse(diff.hasVisibleChanges)
    }
}
