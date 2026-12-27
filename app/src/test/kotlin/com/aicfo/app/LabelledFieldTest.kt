package com.aicfo.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.aicfo.core.designsystem.component.CfoPinField
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * A field's label is on the field for a screen reader, once, wherever it is drawn.
 * Why:    at a large font `CfoLabelledField` draws the label above the box. Drawn as plain text it would
 *         be read twice, or leave the field with no name. Tested here, as [ListRowLayoutTest] is,
 *         because the design system has no Robolectric.
 * Result: one named field at either size, and it still accepts typing.
 * Changelog: 2026-12-27 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class LabelledFieldTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val named = hasText(LABEL) or hasContentDescription(LABEL)

    /** Input: the normal font. Output: one node carries the label, and it is the field. */
    @Test
    fun `the label names the field once at the normal font`() {
        render(fontScale = 1f)

        compose.onAllNodes(named).assertCountEquals(1)
        compose.onAllNodes(named and hasSetTextAction()).assertCountEquals(1)
    }

    /** Input: 200% font, where the label is above the box. Output: the same, and typing arrives. */
    @Test
    fun `the label names the field once at a large font`() {
        val typed = render(fontScale = 2f)

        compose.onAllNodes(named).assertCountEquals(1)
        compose.onAllNodes(named and hasSetTextAction()).assertCountEquals(1)
        compose.onNodeWithContentDescription(LABEL).performTextInput("1234")
        assertEquals(listOf("1234"), typed)
    }

    /** Result: a PIN field on screen. Input: [fontScale]. Output: everything typed into it. */
    private fun render(fontScale: Float): List<String> {
        val typed = mutableListOf<String>()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                CfoTheme { CfoPinField(value = "", onValueChange = { typed += it }, label = LABEL) }
            }
        }
        return typed
    }

    private companion object {
        const val LABEL = "Choose a PIN"
    }
}
