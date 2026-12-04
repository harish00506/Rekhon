package com.aicfo.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Where a list row puts its trailing amount (UI audit 2026-12-03).
 *
 * Why:  beside the text, the amount is measured first at full width. At a 200% font the account
 *       name was left a few dp and broke into "HDF / C / Savi / ngs". The row now stacks the
 *       amount under the text from a font scale of 1.5. A layout rule needs a layout test: no
 *       semantics assertion can see a word falling apart.
 * What: the amount's bounds relative to the title's, at 1.0 and at 2.0 font scale.
 * Result: a regression back to side-by-side at large fonts, or to stacking at normal size, fails.
 * Changelog: 2026-12-03 — Created for the UI audit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class ListRowLayoutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Input: font scale 1.0. Output: asserts the amount sits to the right of the title, not under it. */
    @Test
    fun `at normal size the amount sits beside the text`() {
        render(fontScale = 1f)

        val title = compose.onNodeWithText(TITLE).getUnclippedBoundsInRoot()
        val amount = compose.onNodeWithText(AMOUNT).getUnclippedBoundsInRoot()
        assertTrue("amount should start right of the title", amount.left >= title.right)
    }

    /** Input: font scale 2.0. Output: asserts the amount sits below the title and keeps its width. */
    @Test
    fun `at 200 percent the amount goes under the text`() {
        render(fontScale = 2f)

        val title = compose.onNodeWithText(TITLE).getUnclippedBoundsInRoot()
        val amount = compose.onNodeWithText(AMOUNT).getUnclippedBoundsInRoot()
        assertTrue("amount should start below the title", amount.top >= title.bottom)
        val titleWidth = title.right - title.left
        val amountWidth = amount.right - amount.left
        assertTrue("the title must keep a usable width", titleWidth > amountWidth / 2)
    }

    /** Result: one row with a title and a trailing amount. Input: [fontScale]. Output: none. */
    private fun render(fontScale: Float) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                CfoTheme {
                    CfoListRow(title = TITLE, supporting = "Bank account", trailing = { Text(AMOUNT) })
                }
            }
        }
    }

    private companion object {
        const val TITLE = "HDFC Savings"
        const val AMOUNT = "+₹75,480.00"
    }
}
