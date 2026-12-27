package com.aicfo.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.aicfo.core.datastore.ThemeSetting
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.designsystem.theme.accent.HexColor
import com.aicfo.core.designsystem.theme.accent.HexColorError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Appearance card's UI (Rekhon redesign; ADR-0083).
 *
 * Why:  the view model tests prove the rules; these prove the card shows them — the refusal
 *       message in words, the sample only for a code that parses, the swatches announced by their
 *       hex code, and every control sending the right event.
 * What: the stateless [AppearanceSection] driven with fixed states.
 * Result: a broken binding between state and card fails here.
 * Changelog: 2026-11-25 — Created.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h2000dp")
class AppearanceSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<SettingsEvent>()

    private fun text(
        id: Int,
        vararg args: Any,
    ): String = compose.activity.getString(id, *args)

    /** Input: [state]. Output: the card on screen, recording events. */
    private fun show(state: AppearanceUiState) =
        compose.setContent { CfoTheme { Column { AppearanceSection(state = state, onEvent = { events += it }) } } }

    @Test
    fun `a refused code says how to fix it`() {
        show(AppearanceUiState(accentInput = "#12345Z", accentError = HexColorError.BAD_CHARACTER))

        compose.onNodeWithText(text(R.string.settings_accent_error_character)).assertIsDisplayed()
    }

    @Test
    fun `a code that parses gets a live sample`() {
        show(AppearanceUiState(accentInput = "#6D28D9"))
        compose.onNodeWithTag(TAG_SAMPLE).assertIsDisplayed()
    }

    @Test
    fun `no sample while the code does not parse`() {
        // Four digits: neither shorthand nor full, so there is nothing to preview yet.
        show(AppearanceUiState(accentInput = "#6D28"))

        compose.onNodeWithTag(TAG_SAMPLE).assertDoesNotExist()
    }

    @Test
    fun `the sample is drawn but not offered as a button`() {
        show(AppearanceUiState(accentInput = "#6D28D9"))

        compose.onNodeWithText(text(R.string.settings_accent_preview_sample)).assertDoesNotExist()
    }

    @Test
    fun `every mode row is a full touch target`() {
        show(AppearanceUiState())

        listOf(R.string.settings_theme_system, R.string.settings_theme_light, R.string.settings_theme_dark)
            .forEach { compose.onNodeWithText(text(it)).assertHeightIsAtLeast(CfoDimens.minTouchTarget) }
    }

    @Test
    fun `typing sends the text`() {
        show(AppearanceUiState(accentInput = "#2DD4BF"))

        compose.onNodeWithTag(TAG_FIELD).performTextReplacement("#F59E0B")

        assertEquals(AppearanceEvent.AccentInputChanged("#F59E0B"), events.single())
    }

    @Test
    fun `apply sends apply for a new code`() {
        show(AppearanceUiState(accentInput = "#F59E0B"))
        compose.onNodeWithTag(TAG_APPLY).performClick()
        assertTrue(events.contains(AppearanceEvent.ApplyAccent))
    }

    @Test
    fun `apply is off when the field holds the colour already in use`() {
        show(AppearanceUiState(accentInput = "#2DD4BF"))

        compose.onNodeWithTag(TAG_APPLY).assertIsNotEnabled()
    }

    @Test
    fun `a swatch is announced by its code and applies it`() {
        show(AppearanceUiState(accentInput = "#2DD4BF"))

        val violet = text(R.string.settings_accent_preset_description, "#8B5CF6")
        compose.onNodeWithContentDescription(violet).performClick()

        assertEquals(AppearanceEvent.AccentPresetChosen(HexColor(0x8B5CF6)), events.single())
    }

    @Test
    fun `the stored mode is selected and choosing another sends it`() {
        show(AppearanceUiState(theme = ThemeSetting.DARK, accentInput = "#2DD4BF"))

        compose.onNodeWithText(text(R.string.settings_theme_dark)).assertIsSelected()
        compose.onNodeWithText(text(R.string.settings_theme_light)).performClick()

        assertEquals(AppearanceEvent.ThemeChosen(ThemeSetting.LIGHT), events.single())
    }

    /** Input: [hidden]. Output: the hide-amounts card on screen, recording events. */
    private fun showHideAmounts(hidden: Boolean) =
        compose.setContent { CfoTheme { Column { HideAmountsRow(hidden = hidden, onEvent = { events += it }) } } }

    @Test
    fun `the hide-amounts switch shows its state and explains itself`() {
        showHideAmounts(hidden = true)

        compose.onNodeWithText(text(R.string.settings_hide_amounts_title)).assertIsDisplayed()
        compose.onNodeWithText("Show ₹•••• instead of every figure").assertIsDisplayed()
        compose.onNodeWithTag(TAG_HIDE_AMOUNTS).assertIsOn()
    }

    @Test
    fun `tapping the row anywhere turns hiding on`() {
        showHideAmounts(hidden = false)

        compose.onNodeWithTag(TAG_HIDE_AMOUNTS).assertIsOff().performClick()

        assertEquals(AppearanceEvent.HideAmountsChanged(true), events.single())
    }

    @Test
    fun `tapping it again turns hiding off`() {
        showHideAmounts(hidden = true)

        compose.onNodeWithText(text(R.string.settings_hide_amounts_title)).performClick()

        assertEquals(AppearanceEvent.HideAmountsChanged(false), events.single())
    }
}
