// SPDX-FileCopyrightText: 2026 Nico Ruge
// SPDX-License-Identifier: GPL-3.0-only

package com.nruge.iceinfo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.nruge.iceinfo.R
import com.nruge.iceinfo.model.MenuCategory
import kotlinx.coroutines.launch

/** Äußere/innere Eckradien der segmentierten Expressive-Listen (Gruppe wirkt wie eine Karte). */
internal val SegmentOuterRadius = 24.dp
internal val SegmentInnerRadius = 6.dp

/** Form eines Segments je nach Position in der Gruppe. */
internal fun segmentShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) SegmentOuterRadius else SegmentInnerRadius
    val bottom = if (index == count - 1) SegmentOuterRadius else SegmentInnerRadius
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * Speisekarten-Sektion am Ende des Home-Screens (ehemals eigener Bottom-Tab).
 *
 * Wird als Abschnitt in die LazyColumn des Home-Screens eingehängt, damit die
 * Kategorie-Überschriften echte Sticky-Header der Seiten-Scrollliste sind.
 * Eingeklappt wird nur die Toggle-Karte gerendert — das Menü lädt erst beim
 * Aufklappen (siehe HomeScreen).
 *
 * @param chipsItemIndex Index des Chip-Row-Items in der umgebenden Liste;
 *   die Kategorie-Header folgen direkt dahinter (je Kategorie: Header + Karte).
 */
fun LazyListScope.menuSection(
    categories: List<MenuCategory>,
    isLoading: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    listState: LazyListState,
    chipsItemIndex: Int
) {
    item(key = "menu_toggle") {
        SectionToggleCard(
            icon = Icons.Default.Restaurant,
            polygon = MaterialShapes.Cookie9Sided,
            title = stringResource(R.string.nav_menu),
            subtitle = stringResource(R.string.menu_disclaimer),
            expanded = expanded,
            onClick = onToggleExpanded
        )
    }
    if (!expanded) return

    when {
        isLoading && categories.isEmpty() -> item(key = "menu_loading") {
            MenuLoading()
        }

        categories.isEmpty() -> item(key = "menu_empty") {
            MenuEmptyState()
        }

        else -> {
            // Die Chip-Leiste klebt oben, solange die Speisekarte sichtbar ist; sie zeigt
            // zugleich die aktive Kategorie, daher sind die Überschriften normale Items.
            stickyHeader(key = "menu_chips") {
                MenuCategoryChips(
                    categories = categories,
                    listState = listState,
                    chipsItemIndex = chipsItemIndex
                )
            }
            categories.forEach { category ->
                item(key = "menu_header_${category.title}") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        MenuSectionHeader(category.title, category.items.size)
                    }
                }
                item(key = "menu_card_${category.title}") {
                    // Segmentierte Gruppe: jedes Gericht ein eigenes Segment, außen stark,
                    // innen schwach gerundet — Material-3-Expressive-Listenmuster.
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        category.items.forEachIndexed { index, menuItem ->
                            Surface(
                                shape = segmentShape(index, category.items.size),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MenuItemRow(menuItem)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Aufklappbare Kopf-Karte einer Home-Sektion (Speisekarte, Podcasts): Icon, Titel,
 * Untertitel und Chevron. Aufgeklappt färbt sie sich ein und „dockt“ an den Inhalt an.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SectionToggleCard(
    icon: ImageVector,
    polygon: RoundedPolygon,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val motion = MaterialTheme.motionScheme
    // Aufgeklappt: untere Ecken ziehen sich zusammen → Karte „dockt“ an die Liste an.
    val bottomRadius by animateDpAsState(
        targetValue = if (expanded) SegmentInnerRadius else SegmentOuterRadius,
        animationSpec = motion.defaultSpatialSpec(),
        label = "menuToggleRadius"
    )
    val containerColor by animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "menuToggleColor"
    )
    val contentColor = if (expanded) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(
            topStart = SegmentOuterRadius,
            topEnd = SegmentOuterRadius,
            bottomStart = bottomRadius,
            bottomEnd = bottomRadius
        ),
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ShapeIcon(
                icon = icon,
                polygon = polygon,
                containerColor = if (expanded) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                contentColor = if (expanded) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.72f)
                )
            }
            val chevronRotation by animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = motion.defaultSpatialSpec(),
                label = "menuChevron"
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (expanded) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MenuLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        ContainedLoadingIndicator()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MenuEmptyState() {
    Surface(
        shape = RoundedCornerShape(SegmentOuterRadius),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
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
                text = stringResource(R.string.menu_no_connection),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MenuCategoryChips(
    categories: List<MenuCategory>,
    listState: LazyListState,
    chipsItemIndex: Int
) {
    val chipRowState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Listenindex der Überschrift von Kategorie i (Chips + je Kategorie Header/Karte)
    fun headerIndex(i: Int) = chipsItemIndex + 1 + 2 * i

    // Höhe der klebenden Leiste: Überschriften, die darunter verschwinden, gelten als „oben“.
    var barHeightPx by remember { mutableIntStateOf(0) }

    val activeIndex by remember(categories, chipsItemIndex) {
        derivedStateOf {
            val visible = listState.layoutInfo.visibleItemsInfo
            val firstVisible = listState.firstVisibleItemIndex
            categories.indices.lastOrNull { i ->
                val header = visible.firstOrNull { it.index == headerIndex(i) }
                if (header != null) {
                    header.offset <= barHeightPx + 1
                } else {
                    headerIndex(i) < firstVisible
                }
            } ?: 0
        }
    }
    LaunchedEffect(activeIndex) {
        chipRowState.animateScrollToItem(activeIndex)
    }

    // Leiste klebt oben: über die 16-dp-Seitenränder der Liste hinaus ziehen, damit
    // darunter durchscrollende Karten auch am Rand verdeckt werden.
    val sideInset = 16.dp
    // Toggle-Buttons morphen beim Auswählen von Pille zu abgerundetem Quadrat.
    LazyRow(
        state = chipRowState,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = sideInset, vertical = 8.dp),
        modifier = Modifier
            .layout { measurable, constraints ->
                val extra = (sideInset * 2).roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = constraints.maxWidth + extra,
                        maxWidth = constraints.maxWidth + extra
                    )
                )
                layout(constraints.maxWidth, placeable.height) {
                    placeable.place(-sideInset.roundToPx(), 0)
                }
            }
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .onSizeChanged { barHeightPx = it.height }
    ) {
        itemsIndexed(categories) { i, category ->
            ToggleButton(
                checked = i == activeIndex,
                onCheckedChange = {
                    scope.launch {
                        // Überschrift direkt unter die klebende Leiste scrollen.
                        listState.animateScrollToItem(headerIndex(i), -barHeightPx)
                    }
                },
                colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(category.title, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MenuSectionHeader(title: String, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f, fill = false)
        )
        Text(
            text = pluralStringResource(R.plurals.menu_item_count, count, count),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
