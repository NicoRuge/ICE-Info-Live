// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JourneyRepositoryTest {
    private val journeysKey = stringPreferencesKey("saved_journeys")
    private val backupKey = stringPreferencesKey("saved_journeys_unreadable")

    @Test
    fun `lesbarer Bestand wird ohne Sicherung geliefert`() {
        val journeys = sampleJourneys.take(2)
        val prefs = mutablePreferencesOf(journeysKey to JourneyRepository.encodeJourneys(journeys))

        assertEquals(journeys, JourneyRepository.readJourneysForEdit(prefs))
        assertNull(prefs[backupKey])
    }

    @Test
    fun `unlesbarer Bestand wird vor dem Ueberschreiben gesichert`() {
        val prefs = mutablePreferencesOf(journeysKey to "[{defekt")

        assertEquals(emptyList<Any>(), JourneyRepository.readJourneysForEdit(prefs))
        assertEquals("[{defekt", prefs[backupKey])
    }

    @Test
    fun `vorhandene Sicherung bleibt erhalten`() {
        val prefs = mutablePreferencesOf(journeysKey to "zweiter Defekt", backupKey to "erster Defekt")

        JourneyRepository.readJourneysForEdit(prefs)

        assertEquals("erster Defekt", prefs[backupKey])
    }

    @Test
    fun `leerer Speicher liefert leere Liste`() {
        assertEquals(emptyList<Any>(), JourneyRepository.readJourneysForEdit(mutablePreferencesOf()))
    }
}
