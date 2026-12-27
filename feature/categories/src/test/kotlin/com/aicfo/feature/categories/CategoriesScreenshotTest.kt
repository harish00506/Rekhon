package com.aicfo.feature.categories

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the category taxonomy — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  this screen renders a two-level tree with a nature chip on every row, and the editor opens
 *       as a sheet **above** the tree. The screen's own comment records why it is not lazy: with the
 *       list lazy the sheet itself could not scroll, and at 200% font Save was simply unreachable.
 *       That is a defect a render finds and a state test cannot, so the 200% baseline here is not a
 *       formality — it is the regression guard for a bug this screen already had.
 * What: the seeded taxonomy, and the editor open over it.
 * Result: a visual diff fails the build when the tree's indentation, the nature chips or the sheet
 *         move unintentionally, and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 */
class CategoriesScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a seeded taxonomy with children. Output: records/verifies the baseline. */
    @Test
    fun loaded_light() {
        paparazzi.snapshot { Screen(loaded(), darkTheme = false) }
    }

    /** Input: the same taxonomy in dark mode. Output: proves the nature chips are genuinely themed. */
    @Test
    fun loaded_dark() {
        paparazzi.snapshot { Screen(loaded(), darkTheme = true) }
    }

    /**
     * Input:  the same taxonomy at a 2x font scale.
     * Output: the accessibility case, and the one this screen has already failed once: a row is a
     *         name plus a chip, and a child row is that again, indented.
     */
    @Test
    fun loaded_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(loaded(), darkTheme = false) }
    }

    /**
     * Input:  the editor open on an existing category.
     * Output: the sheet over the tree — the state whose Save button is the thing that went missing
     *         at 200% font before the screen stopped being lazy.
     */
    @Test
    fun editing_light() {
        paparazzi.snapshot { Screen(editing(), darkTheme = false) }
    }

    /** The same at 200% font: the ticked chips must wrap, not clip (2026-12-27). */
    @Test
    fun editing_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(editing(), darkTheme = false) }
    }

    /** Result: the sheet open on Groceries, over the tree. Input: none. Output: [CategoriesUiState]. */
    private fun editing(): CategoriesUiState =
        loaded().copy(
            editing =
                CategoryEditorState(
                    id = "category:groceries",
                    name = "Groceries",
                    nature = CategoryNature.NEED,
                    parentId = "category:food",
                ),
        )

    /**
     * A taxonomy with both levels and three of the five natures (§8.3).
     * Result: the state. Input: none. Output: [CategoriesUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun loaded(): CategoriesUiState =
        CategoriesUiState(
            isLoading = false,
            categories =
                listOf(
                    Category(id = "category:food", name = "Food", nature = CategoryNature.NEED),
                    Category(
                        id = "category:groceries",
                        name = "Groceries",
                        nature = CategoryNature.NEED,
                        parentId = "category:food",
                    ),
                    Category(
                        id = "category:dining",
                        name = "Dining out",
                        nature = CategoryNature.WANT,
                        parentId = "category:food",
                    ),
                    Category(id = "category:sip", name = "SIP", nature = CategoryNature.INVEST),
                    Category(id = "category:emi", name = "Home loan EMI", nature = CategoryNature.LIABILITY),
                ),
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `CategoriesContent` scrolls and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: CategoriesUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                CategoriesContent(uiState = uiState, onEvent = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
