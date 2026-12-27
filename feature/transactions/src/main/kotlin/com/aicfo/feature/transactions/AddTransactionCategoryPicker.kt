package com.aicfo.feature.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aicfo.core.designsystem.component.CfoCategoryGlyph
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Category

/*
 * The add screen's category grid (FR-TXN-002; 2026-12-11).
 *
 * Why:  split out of AddTransactionPickers.kt when the category pictures took that file past
 *       detekt's function ceiling; the grid, its tile and its badge are one piece.
 * Changelog: 2026-12-11 — Created (moved from AddTransactionPickers.kt).
 */

/**
 * FR-TXN-002's middle step — the categories, as a grid of round tiles.
 * Why:    **hidden when the profile has no categories**: an empty picker reads as a broken one.
 *         Tiles rather than text chips because that is how other finance apps show categories, and
 *         a 48dp circle is a bigger target than a chip (Fitts). Each tile shows the category's
 *         picture ([CfoCategoryGlyph]; its initial when none fits) and a tick badge once selected, so
 *         the choice is visible without colour. Tapping the selected tile again clears it.
 * Result: the section, or nothing. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.1 (as chips).
 *            2026-08-10 — Issue 4.2: the suggestion line under the chips.
 *            2026-12-11 — Chips became a tile grid; tiles gained category pictures.
 *            2026-12-27 — The section title is a heading.
 */
@Composable
internal fun CategoryPicker(
    uiState: AddTransactionUiState,
    onEvent: (AddTransactionEvent) -> Unit,
) {
    if (!uiState.hasCategories) return
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        Text(
            text = stringResource(R.string.add_txn_category),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        CategoryTileGrid(
            categories = uiState.categories,
            selectedId = uiState.selectedCategoryId,
            onSelect = { id -> onEvent(AddTransactionEvent.CategorySelected(id)) },
        )
        SuggestionNote(uiState.suggestion, onEvent)
    }
}

/**
 * The category tiles, wrapped to the width available, one of them optionally selected.
 * Why:    the add screen and the edit sheet (FR-TXN-005) pick a category the same way, so the
 *         tiles are drawn once. Tapping the selected tile clears it.
 * Result: the composition.
 * Input:  [categories] — in the order to show; [selectedId] — the chosen id, or `null`;
 *         [onSelect] — called with the tapped id, or `null` when the selected tile is tapped again.
 * Output: none.
 * Changelog: 2026-12-20 — Extracted from [CategoryPicker] for the edit sheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryTileGrid(
    categories: List<Category>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
    ) {
        categories.forEach { category ->
            val selected = category.id == selectedId
            CategoryTile(category = category, selected = selected) { onSelect(if (selected) null else category.id) }
        }
    }
}

/**
 * One category tile: a circle with the category's picture and the name under it.
 * Why:    the picture is what the eye finds first (recognition over recall); the name stays under
 *         it, so the icon never carries the meaning alone (P-02). Selected, the circle fills with
 *         the accent **and** gains a tick badge, so the choice also reads in greyscale.
 * Result: a selectable tile announced by the name alone. Input: [category]; [selected]; [onClick].
 * Output: none. Changelog: 2026-12-11 — Created.
 *            2026-12-25 — A wider tile and two lines: "Subscriptions" was cut to "Subscripti…".
 *            2026-12-11 — The category's icon instead of its initial; the tick became a badge.
 */
@Composable
private fun CategoryTile(
    category: Category,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
        modifier =
            Modifier
                .width(tileWidth())
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = CfoDimens.spaceXs),
    ) {
        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(CfoDimens.iconTile)
                        .background(if (selected) colors.primary else colors.surfaceVariant, CircleShape),
            ) {
                CategoryMark(category = category, tint = if (selected) colors.onPrimary else colors.onSurfaceVariant)
            }
            if (selected) SelectedBadge(modifier = Modifier.align(Alignment.BottomEnd))
        }
        Text(
            text = category.name,
            // Hyphenated, so a long single word breaks as one rather than mid-syllable.
            style = MaterialTheme.typography.labelMedium.copy(hyphens = Hyphens.Auto),
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The category's picture, or its initial when [CfoCategoryGlyph] has none for it.
 * Result: an icon or a letter, both hidden from accessibility (the name below is announced).
 * Input: [category]; [tint]. Output: none. Changelog: 2026-12-11 — Created.
 */
@Composable
private fun CategoryMark(
    category: Category,
    tint: Color,
) {
    val icon = remember(category.id, category.name) { CfoCategoryGlyph.forCategory(category) }
    if (icon != null) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
    } else {
        Text(
            text = category.name.take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = tint,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/**
 * A small tick on the tile's corner, ringed in the surface colour so it stands off the circle.
 * Result: the badge. Input: [modifier]. Output: none. Changelog: 2026-12-11 — Created.
 */
@Composable
private fun SelectedBadge(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(BADGE_SIZE)
                .background(colors.surface, CircleShape)
                .padding(BADGE_RING)
                .background(colors.secondary, CircleShape),
    ) {
        Icon(CfoIcons.Check, contentDescription = null, tint = colors.onSecondary, modifier = Modifier.size(BADGE_ICON))
    }
}

/** The tick badge: its size, the surface ring around it, and the tick inside. */
private val BADGE_SIZE = 20.dp
private val BADGE_RING = 2.dp
private val BADGE_ICON = 12.dp

/**
 * A tile's width at the user's font size.
 * Why:    a fixed width cut "Dining out" to "Dini…" at 200%. The cap keeps two tiles to a row on a
 *         360dp phone.
 * Result: the width. Input: none. Output: [Dp]. Changelog: 2026-12-25 — Created.
 */
@Composable
private fun tileWidth(): Dp = (TILE_WIDTH * LocalDensity.current.fontScale).coerceIn(TILE_WIDTH, MAX_TILE_WIDTH)

/** Four tiles to a row on a phone, with the name readable under each. */
private val TILE_WIDTH = 84.dp

/** The widest a tile grows at a large font. */
private val MAX_TILE_WIDTH = 156.dp
