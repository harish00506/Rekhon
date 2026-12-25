package com.aicfo.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoStatRow
import com.aicfo.core.designsystem.component.CfoStatTile
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Where a pair of stat tiles goes when a figure does not fit in half the width (screen review
 * 2026-12-24).
 *
 * Why:  an amount never wraps, so in a tile too narrow for it the last digits were cut off: at a
 *       200% font "₹24,285.07" read as "₹24,285.0", which is a different number. A layout rule needs
 *       a layout test, because the full text is in the semantics tree either way.
 * What: the two tiles' positions with short amounts, with a large font, and with a crore-sized
 *       amount at normal size.
 * Result: a regression back to two fixed halves fails here.
 * Changelog: 2026-12-24 — Created for the screen review.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // The legacy mode measures every character as one pixel.
class StatRowLayoutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Input: two short amounts at font scale 1.0. Output: asserts the tiles share a row. */
    @Test
    fun `amounts that fit sit side by side`() {
        render(Money(24_285_07L), fontScale = 1f)

        val first = compose.onNodeWithText("First").getUnclippedBoundsInRoot()
        val second = compose.onNodeWithText("Second").getUnclippedBoundsInRoot()
        assertEquals("the tiles should share a row", first.top, second.top)
        assertTrue("the second tile should start right of the first", second.left > first.left)
    }

    /** Input: the same amounts at font scale 2.0. Output: asserts the second tile is underneath. */
    @Test
    fun `at 200 percent the tiles stack so no digit is cut`() {
        render(Money(24_285_07L), fontScale = 2f)

        assertStacked()
    }

    /** Input: a crore-sized amount at font scale 1.0. Output: asserts it stacks at normal size too. */
    @Test
    fun `a long amount stacks at normal size`() {
        render(Money(123_45_67_89_012_34L), fontScale = 1f)

        assertStacked()
    }

    /** Result: fails unless the second tile starts below the first, at the same left edge. */
    private fun assertStacked() {
        val first = compose.onNodeWithText("First").getUnclippedBoundsInRoot()
        val second = compose.onNodeWithText("Second").getUnclippedBoundsInRoot()
        assertTrue("the second tile should start below the first", second.top >= first.bottom)
        assertEquals("both tiles should start at the same edge", first.left, second.left)
    }

    /** Result: one stat row. Input: [amount] — the first figure; [fontScale]. Output: none. */
    private fun render(
        amount: Money,
        fontScale: Float,
    ) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                CfoTheme {
                    CfoStatRow(
                        first = { m -> Tile("First", amount, m) },
                        second = { m -> Tile("Second", Money(40_000_00L), m) },
                    )
                }
            }
        }
    }

    /** Result: one labelled tile. Input: [label]; [amount]; [modifier]. Output: none. */
    @Composable
    private fun Tile(
        label: String,
        amount: Money,
        modifier: Modifier,
    ) {
        CfoStatTile(label, modifier) { CfoAmountText(amount, showSign = false) }
    }
}
