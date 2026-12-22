// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.Podcast
import com.nruge.iceinfo.model.PodcastEpisode

/**
 * Podcast-Sektion am Ende des Home-Screens, direkt unter der Speisekarte (ehemals eigener Tab).
 *
 * Eingeklappt wird nur die Toggle-Karte gerendert — die Liste lädt erst beim Aufklappen
 * (siehe HomeScreen). Ein Tipp auf einen Podcast klappt seine Folgen auf; "Im Browser
 * anhören" öffnet die Portal-Seite.
 *
 * Die Toggle-Karte ist ein Sticky-Header: So löst sie die klebende Chip-Leiste der
 * Speisekarte ab, und jede aufgeklappte Podcast-Zeile (ebenfalls Sticky-Header) schiebt
 * sie wiederum weg, während deren Folgen durchscrollen.
 *
 * @param episodesByHref gecachte Folgen je Podcast-Pfad (href).
 * @param episodesLoadingFor href des Podcasts, dessen Folgen gerade laden.
 * @param expandedHref href des aufgeklappten Podcasts (State liegt im HomeScreen).
 * @param onLoadEpisodes lädt die Folgen eines Podcasts (beim Aufklappen).
 */
fun LazyListScope.podcastSection(
    podcasts: List<Podcast>,
    isLoading: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    episodesByHref: Map<String, List<PodcastEpisode>>,
    episodesLoadingFor: String?,
    expandedHref: String?,
    onExpandedHrefChange: (String?) -> Unit,
    onLoadEpisodes: (Podcast) -> Unit
) {
    stickyHeader(key = "podcast_toggle") {
        SectionToggleCard(
            icon = Icons.Default.Podcasts,
            polygon = MaterialShapes.Cookie9Sided,
            title = stringResource(R.string.podcast_section_title),
            subtitle = stringResource(R.string.podcast_section_subtitle),
            expanded = expanded,
            onClick = onToggleExpanded
        )
    }
    if (!expanded) return

    when {
        podcasts.isEmpty() && isLoading -> item(key = "podcast_loading") { PodcastsLoadingBox() }

        podcasts.isEmpty() -> item(key = "podcast_empty") { PodcastsEmptyBox() }

        else -> podcasts.forEach { podcast ->
            val rowExpanded = expandedHref == podcast.href

            stickyHeader(key = "podcast_row_${podcast.href}") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PodcastListRow(
                        podcast = podcast,
                        expanded = rowExpanded,
                        onClick = {
                            onExpandedHrefChange(if (rowExpanded) null else podcast.href)
                            if (!rowExpanded) onLoadEpisodes(podcast)
                        }
                    )
                }
            }

            if (rowExpanded) {
                item(key = "podcast_eps_${podcast.href}") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PodcastEpisodes(
                            podcast = podcast,
                            episodes = episodesByHref[podcast.href],
                            isLoading = episodesLoadingFor == podcast.href
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodcastEpisodes(
    podcast: Podcast,
    episodes: List<PodcastEpisode>?,
    isLoading: Boolean
) {
    val uriHandler = LocalUriHandler.current
    Column(modifier = Modifier.fillMaxWidth()) {
        when {
            isLoading && episodes == null -> PodcastsLoadingBox()

            episodes != null && episodes.isNotEmpty() -> {
                Text(
                    text = stringResource(R.string.podcast_episodes_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                )
                episodes.forEach { episode ->
                    PodcastEpisodeRow(episode)
                }
            }

            else -> Text(
                text = stringResource(R.string.podcast_episodes_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            FilledTonalButton(onClick = { uriHandler.openUri(podcastPortalUrl(podcast)) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.podcast_open_portal))
            }
        }
    }
}

/** Host für die relativen Portal-Pfade (Bild + Deeplink). */
const val PODCAST_BASE_URL = "https://iceportal.de/"

/** Vollständiger Deeplink auf die Podcast-Seite im Bordportal. */
fun podcastPortalUrl(podcast: Podcast): String = PODCAST_BASE_URL + podcast.href.trimStart('/')

/** Laufzeit in Sekunden als lesbaren String (z.B. "14 Min" oder "1 Std 2 Min"). */
@Composable
fun formatPodcastDuration(seconds: Int): String {
    if (seconds <= 0) return ""
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return if (h > 0) {
        stringResource(R.string.podcast_duration_hour_min, h, m)
    } else {
        stringResource(R.string.podcast_duration_min, m.coerceAtLeast(1))
    }
}

/**
 * Listenzeile eines Podcasts: Bild, Titel, Kategorie, Folgenanzahl und Aufklapp-Pfeil.
 * Ein Tipp ruft [onClick] auf (z.B. um die Folgen aufzuklappen).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PodcastListRow(podcast: Podcast, expanded: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = PODCAST_BASE_URL + podcast.imageUrl,
            contentDescription = podcast.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = podcast.title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (podcast.badge.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = podcast.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (podcast.category.isNotBlank()) {
                Text(
                    text = podcast.category,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (podcast.episodes > 0) {
                Text(
                    text = pluralStringResource(R.plurals.podcast_episode_count, podcast.episodes, podcast.episodes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        val chevronRotation by animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            label = "podcastRowChevron"
        )
        Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(chevronRotation)
        )
    }
}

/** Eine einzelne Folge: Titel, Laufzeit und (gekürzte) Beschreibung. */
@Composable
fun PodcastEpisodeRow(episode: PodcastEpisode) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = episode.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val duration = formatPodcastDuration(episode.durationSec)
        if (duration.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = duration,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (episode.description.isNotBlank()) {
            Text(
                text = episode.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PodcastsLoadingBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        ContainedLoadingIndicator()
    }
}

@Composable
fun PodcastsEmptyBox() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShapeIcon(
            icon = Icons.Default.WifiOff,
            polygon = MaterialShapes.SoftBurst,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            size = 56.dp,
            iconSize = 26.dp
        )
        Text(
            text = stringResource(R.string.podcast_no_connection),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
