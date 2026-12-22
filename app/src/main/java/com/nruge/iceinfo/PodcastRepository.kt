// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo

import android.util.Log
import com.nruge.iceinfo.model.Podcast
import com.nruge.iceinfo.model.PodcastDetailResponse
import com.nruge.iceinfo.model.PodcastEpisode
import com.nruge.iceinfo.model.PodcastPageResponse
import com.nruge.iceinfo.util.ICE_HOSTS
import com.nruge.iceinfo.util.buildIceHttpClient
import io.ktor.client.call.*
import io.ktor.client.request.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Lädt die Podcast-Liste aus dem ICE-Bordportal (`/api1/rs/page/podcasts`).
 *
 * Es werden ausschließlich Metadaten angezeigt (Titel, Kategorie, Bild, Folgenanzahl).
 * Die Wiedergabe selbst findet im Browser auf dem Bordportal statt — in der App gibt es
 * nur den Deeplink. Eine Laufzeit pro Podcast liefert die Liste nicht; die stünde nur
 * je Folge auf der Detailseite und würde pro Podcast einen eigenen Request kosten.
 */
object PodcastRepository {

    private const val API_PATH = "/api1/rs/page/podcasts"
    private val hosts = ICE_HOSTS

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val client = buildIceHttpClient(json)

    suspend fun fetchPodcasts(): List<Podcast> = withContext(Dispatchers.IO) {
        for (host in hosts) {
            try {
                val response = client.get("$host$API_PATH").body<PodcastPageResponse>()
                val podcasts = response.teaserGroups
                    .flatMap { it.items }
                    .mapNotNull { t ->
                        val href = t.navigation?.href?.takeIf { it.isNotBlank() }
                            ?: return@mapNotNull null
                        Podcast(
                            title = t.title,
                            category = t.subtitle,
                            href = href,
                            imageUrl = t.picture?.images?.firstOrNull()?.src.orEmpty(),
                            episodes = t.episodes,
                            badge = t.marker?.text.orEmpty()
                        )
                    }
                    .filter { it.title.isNotBlank() }
                if (podcasts.isNotEmpty()) {
                    Log.d("PodcastRepo", "✓ ${podcasts.size} Podcasts geladen")
                    return@withContext podcasts
                }
            } catch (e: Exception) {
                Log.w("PodcastRepo", "GET $host$API_PATH failed: ${e.message}")
            }
        }
        emptyList()
    }

    /**
     * Lädt die Folgen eines Podcasts über seine Detailseite.
     *
     * @param href Portal-Pfad des Podcasts, z.B. "/podcasts/aha-alltagswissen".
     */
    suspend fun fetchEpisodes(href: String): List<PodcastEpisode> = withContext(Dispatchers.IO) {
        val path = "/api1/rs/page" + if (href.startsWith("/")) href else "/$href"
        for (host in hosts) {
            try {
                val response = client.get("$host$path").body<PodcastDetailResponse>()
                val episodes = response.files
                    .filter { it.title.isNotBlank() }
                    .map { f ->
                        PodcastEpisode(
                            title = f.title,
                            durationSec = f.duration,
                            description = f.description,
                            serialNumber = f.serialNumber
                        )
                    }
                if (episodes.isNotEmpty()) {
                    Log.d("PodcastRepo", "✓ ${episodes.size} Folgen für $href")
                    return@withContext episodes
                }
            } catch (e: Exception) {
                Log.w("PodcastRepo", "GET $host$path failed: ${e.message}")
            }
        }
        emptyList()
    }
}
