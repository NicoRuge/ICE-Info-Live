// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nruge.iceinfo.model.PendingRecording
import com.nruge.iceinfo.model.SavedJourney
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.journeyDataStore by preferencesDataStore(name = "journeys")

object JourneyRepository {

    private val JOURNEYS_KEY = stringPreferencesKey("saved_journeys")
    private val PENDING_RECORDING_KEY = stringPreferencesKey("pending_recording")
    private val UNREADABLE_BACKUP_KEY = stringPreferencesKey("saved_journeys_unreadable")
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Gespeicherte Fahrten als Grundlage für eine Änderung. Ist der Bestand nicht lesbar, wird er
     * zuerst gesichert — die Änderung würde ihn sonst unwiederbringlich überschreiben.
     */
    internal fun readJourneysForEdit(prefs: MutablePreferences): List<SavedJourney> {
        val raw = prefs[JOURNEYS_KEY] ?: return emptyList()
        decodeJourneys(raw)?.let { return it }
        if (prefs[UNREADABLE_BACKUP_KEY] == null) prefs[UNREADABLE_BACKUP_KEY] = raw
        return emptyList()
    }

    suspend fun loadJourneys(context: Context): List<SavedJourney> {
        val prefs = context.journeyDataStore.data.first()
        val raw = prefs[JOURNEYS_KEY] ?: return emptyList()
        val loaded = runCatching { json.decodeFromString<List<SavedJourney>>(raw) }
            .getOrDefault(emptyList())
        // Einmalige Migration: Koordinaten alter Aufzeichnungen auf 5 Nachkommastellen
        // kürzen. Bereits gekürzte Punkte bleiben identisch → kein erneutes Schreiben.
        val compacted = loaded.map { journey ->
            if (journey.trackPoints.isEmpty()) {
                journey
            } else {
                journey.copy(trackPoints = journey.trackPoints.map { it.rounded() })
            }
        }
        if (compacted != loaded) {
            context.journeyDataStore.edit { it[JOURNEYS_KEY] = json.encodeToString(compacted) }
        }
        return compacted
    }

    suspend fun saveJourney(context: Context, journey: SavedJourney) {
        context.journeyDataStore.edit { prefs ->
            val current = readJourneysForEdit(prefs)
            prefs[JOURNEYS_KEY] = json.encodeToString(listOf(journey) + current)
        }
    }

    /** Ersetzt die Fahrt mit gleicher id durch die übergebene Version (z. B. nach Bearbeiten). */
    suspend fun updateJourney(context: Context, journey: SavedJourney) {
        context.journeyDataStore.edit { prefs ->
            val current = readJourneysForEdit(prefs)
            prefs[JOURNEYS_KEY] = json.encodeToString(
                current.map { if (it.id == journey.id) journey else it }
            )
        }
    }

    suspend fun deleteJourney(context: Context, id: String) {
        context.journeyDataStore.edit { prefs ->
            val current = readJourneysForEdit(prefs)
            prefs[JOURNEYS_KEY] = json.encodeToString(current.filter { it.id != id })
        }
    }

    // --- Export / Import ----------------------------------------------------

    private val sortFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    /** Serialisiert Fahrten für den Datei-Export (gleiches Format wie der DataStore). */
    fun encodeJourneys(journeys: List<SavedJourney>): String = json.encodeToString(journeys)

    /** Parst eine Export-Datei; null bei ungültigem Inhalt. */
    fun decodeJourneys(raw: String): List<SavedJourney>? = runCatching { json.decodeFromString<List<SavedJourney>>(raw) }.getOrNull()

    /**
     * Führt importierte Fahrten mit den gespeicherten zusammen (Duplikate anhand
     * der id übersprungen) und sortiert nach Abfahrt, neueste zuerst.
     * Liefert die Anzahl neu hinzugefügter Fahrten und die neue Gesamtliste.
     */
    suspend fun importJourneys(context: Context, imported: List<SavedJourney>): Pair<Int, List<SavedJourney>> {
        var added = 0
        var merged: List<SavedJourney> = emptyList()
        context.journeyDataStore.edit { prefs ->
            val current = readJourneysForEdit(prefs)
            val existingIds = current.mapTo(mutableSetOf()) { it.id }
            val new = imported.filter { it.id.isNotBlank() && it.id !in existingIds }
                .map { j -> j.copy(trackPoints = j.trackPoints.map { it.rounded() }) }
            added = new.size
            merged = (current + new).sortedByDescending { sortKey(it) }
            prefs[JOURNEYS_KEY] = json.encodeToString(merged)
        }
        return added to merged
    }

    private fun sortKey(journey: SavedJourney): LocalDateTime = runCatching {
        LocalDateTime.parse("${journey.date} ${journey.departureTime}", sortFormatter)
    }.getOrDefault(LocalDateTime.MIN)

    // --- Zwischenstand einer laufenden Aufzeichnung ------------------------

    suspend fun savePendingRecording(context: Context, pending: PendingRecording) {
        context.journeyDataStore.edit { prefs ->
            prefs[PENDING_RECORDING_KEY] = json.encodeToString(pending)
        }
    }

    suspend fun loadPendingRecording(context: Context): PendingRecording? {
        val raw = context.journeyDataStore.data.first()[PENDING_RECORDING_KEY] ?: return null
        return runCatching { json.decodeFromString<PendingRecording>(raw) }.getOrNull()
    }

    suspend fun clearPendingRecording(context: Context) {
        context.journeyDataStore.edit { prefs -> prefs.remove(PENDING_RECORDING_KEY) }
    }
}
