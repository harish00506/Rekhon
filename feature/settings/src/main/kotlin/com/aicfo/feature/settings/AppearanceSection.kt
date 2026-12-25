package com.aicfo.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.aicfo.core.datastore.ThemeSetting
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoTonalButton
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.designsystem.theme.accent.AccentPalette
import com.aicfo.core.designsystem.theme.accent.HexColor

/**
 * The Appearance card: light/dark, and the accent colour by swatch or hex code (ADR-0083).
 *
 * Why:  the user asked to recolour the app with a hex code. A field alone is hostile to anyone
 *       without a code to hand, so swatches sit above it; and a typed code is previewed in a small
 *       sample drawn in that colour before Apply, so nobody has to recolour the whole app to find
 *       out what `#6D28D9` looks like.
 * What: three mode radios, six swatches, the hex field with its refusal message, a live sample,
 *       Apply and Reset.
 * Result: Apply stores the code; the whole app, lock screen included, redraws in it.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 *            2026-11-29 — Hex field behind "Custom colour…" unless the accent is already custom (ADR-0085).
 *
 * Input:  [state] — the card's slice of the settings state; [onEvent].
 * Output: the rendered card.
 */
@Composable
internal fun AppearanceSection(
    state: AppearanceUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    CfoCard {
        Text(
            text = stringResource(R.string.settings_appearance_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ThemeSetting.entries.forEach { theme ->
            ThemeRow(
                label = stringResource(themeLabel(theme)),
                selected = theme == state.theme,
                onSelect = { onEvent(AppearanceEvent.ThemeChosen(theme)) },
            )
        }
        AccentPicker(state = state, onEvent = onEvent)
    }
}

/**
 * The accent half of the card.
 * Result: swatches, field, sample and buttons. Input: [state], [onEvent]. Output: the composition.
 */
@Composable
private fun AccentPicker(
    state: AppearanceUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    Text(
        text = stringResource(R.string.settings_accent_title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = CfoDimens.spaceSm),
    )
    Text(
        text = stringResource(R.string.settings_accent_body),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    // Wraps on a narrow phone: a Row squashed the last swatch instead (screen scan 2026-12-25). The
    // rings already leave a gap, so a small space keeps all six on one line on most phones.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
    ) {
        AccentPalette.PRESETS.forEach { color ->
            Swatch(
                color = color,
                selected = color == state.appliedAccent,
                onClick = { onEvent(AppearanceEvent.AccentPresetChosen(color)) },
            )
        }
    }
    // Laws-of-UX review (ADR-0085, Occam's razor): six swatches serve almost everyone, so the hex
    // field waits behind "Custom colour…" — open from the start when the accent in use is custom
    // or a code is already being typed, so nothing the user entered is ever hidden.
    var opened by rememberSaveable { mutableStateOf(false) }
    val custom = opened || state.appliedAccent !in AccentPalette.PRESETS || state.accentInput.isNotEmpty()
    if (custom) {
        HexField(state = state, onEvent = onEvent)
    } else {
        TextButton(onClick = { opened = true }) { Text(stringResource(R.string.settings_accent_custom)) }
    }
    state.previewAccent?.let { AccentSample(it) }
    Text(
        text = stringResource(R.string.settings_accent_current, state.appliedAccent.toHexString()),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ApplyResetRow(state = state, onEvent = onEvent)
}

/**
 * Apply and Reset.
 * Result: the two buttons, enabled per [state]. Input: [state], [onEvent]. Output: the row.
 * Changelog: 2026-11-25 — Split out of `AccentPicker` for the 40-line limit.
 */
@Composable
private fun ApplyResetRow(
    state: AppearanceUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        CfoButton(
            text = stringResource(R.string.settings_accent_apply),
            onClick = { onEvent(AppearanceEvent.ApplyAccent) },
            // Enabled for a malformed code too: Apply is what explains *why* it cannot apply.
            enabled = state.canApply || state.previewAccent == null,
            modifier = Modifier.weight(1f).testTag(TAG_APPLY),
        )
        CfoSecondaryButton(
            text = stringResource(R.string.settings_accent_reset),
            onClick = { onEvent(AppearanceEvent.ResetAccent) },
            enabled = state.canReset,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The hex text field and its refusal message.
 * Result: an outlined field showing the typed code's own colour as a leading dot.
 * Input:  [state], [onEvent]. Output: the field.
 */
@Composable
private fun HexField(
    state: AppearanceUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    val error = state.accentError
    OutlinedTextField(
        value = state.accentInput,
        onValueChange = { onEvent(AppearanceEvent.AccentInputChanged(it)) },
        label = { Text(stringResource(R.string.settings_accent_field_label)) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(errorMessage(it))) } },
        leadingIcon = {
            val preview = state.previewAccent
            if (preview != null) {
                Dot(color = Color(preview.toArgbLong()))
            } else {
                Icon(CfoIcons.Palette, contentDescription = null)
            }
        },
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth().testTag(TAG_FIELD),
    )
}

/**
 * A sample drawn in the typed colour, before it is applied.
 * Why:    the cheapest honest preview is the real components in a nested theme — it uses exactly
 *         the derivation the app will, so what the user sees here is what Apply gives them. It
 *         shows a sample label, never a figure: there is no money on this card to show (P-03).
 * Result: an accent pill and a tonal button themed with [accent]. Input: [accent]. Output: it.
 */
@Composable
private fun AccentSample(accent: HexColor) {
    CfoTheme(darkTheme = MaterialTheme.colorScheme.isDarkBackground(), accent = accent) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag(TAG_SAMPLE),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(CfoDimens.minTouchTarget)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.settings_accent_sample_glyph),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            CfoTonalButton(text = stringResource(R.string.settings_accent_preview_sample), onClick = {})
        }
    }
}

/**
 * One tappable swatch.
 * Result: a 40dp circle, outlined in ink when it is the colour in use; announced by its hex code.
 * Input:  [color], [selected], [onClick]. Output: the swatch.
 */
@Composable
private fun Swatch(
    color: HexColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val description = stringResource(R.string.settings_accent_preset_description, color.toHexString())
    Box(
        modifier =
            Modifier
                .size(CfoDimens.minTouchTarget)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .semantics { contentDescription = description }
                .padding(CfoDimens.spaceXs)
                .border(
                    width = if (selected) CfoDimens.spaceXs / 2 else CfoDimens.hairline,
                    color = swatchRing(selected),
                    shape = CircleShape,
                )
                .padding(CfoDimens.spaceXs)
                .background(Color(color.toArgbLong()), CircleShape),
    )
}

/** Input: [selected]. Output: ink for the swatch in use, a hairline for the rest. */
@Composable
private fun swatchRing(selected: Boolean): Color =
    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant

/** A small colour dot for the field's leading slot. Input: [color]. Output: the dot. */
@Composable
private fun Dot(color: Color) {
    Box(modifier = Modifier.size(CfoDimens.spaceLg).background(color, CircleShape))
}

/**
 * One mode radio row.
 * Result: a full-width selectable row. Input: [label], [selected], [onSelect]. Output: the row.
 */
@Composable
private fun ThemeRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
                .padding(vertical = CfoDimens.spaceXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(modifier = Modifier.padding(start = CfoDimens.spaceSm)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * Whether the current theme is dark, read from its background.
 * Why:    the sample's nested theme must match the mode around it, and the mode is not passed down
 *         to this card; the background's luminance is a reliable proxy (ink-dark vs slate-light).
 * Result: true on a dark background. Input: the receiver. Output: [Boolean].
 */
private fun androidx.compose.material3.ColorScheme.isDarkBackground(): Boolean = background.luminance() < HALF

private const val HALF = 0.5f

/** Test tags for the Compose test. */
internal const val TAG_FIELD = "settings_accent_field"
internal const val TAG_APPLY = "settings_accent_apply"
internal const val TAG_SAMPLE = "settings_accent_sample"
