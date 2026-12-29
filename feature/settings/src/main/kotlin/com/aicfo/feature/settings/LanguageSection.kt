package com.aicfo.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.datastore.LanguageSetting
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoRadioRow
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * Which language the app speaks (issue 10.8; SRS §3.5, NFR-011).
 *
 * Why:    a phone in English owned by someone who reads Kannada is the ordinary case here, so the
 *         choice belongs to the app as well as to the device. Every language is listed **in its own
 *         script** — a list of endonyms is how someone finds their language without first being able
 *         to read the one the app is currently in.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-09-28 — Created for issue 10.8, in its own file: `SettingsScreen.kt` was at
 *            detekt's function limit, and a section that lives or dies as a unit is the right
 *            thing to lift out of it.
 *            2026-12-27 — The rows are one group to TalkBack, and the shared [RadioRow].
 */
@Composable
internal fun LanguageSection(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                text = stringResource(R.string.settings_language_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
            ) {
                LanguageSetting.entries.forEach { language ->
                    CfoRadioRow(
                        label = stringResource(languageLabel(language)),
                        selected = language == uiState.language,
                        onSelect = { onEvent(SettingsEvent.LanguageChosen(language)) },
                    )
                }
            }
        }
    }
}

/**
 * Result: a language's name, written in its own script. Input: [language]. Output: a resource id.
 * Why:    a `when` over the enum, so a language added to [LanguageSetting] cannot ship without a
 *         name — it is a compile error rather than a blank row.
 * Changelog: 2026-09-28 — Created for issue 10.8.
 */
internal fun languageLabel(language: LanguageSetting): Int =
    when (language) {
        LanguageSetting.SYSTEM -> R.string.settings_language_system
        LanguageSetting.ENGLISH -> R.string.settings_language_english
        LanguageSetting.HINDI -> R.string.settings_language_hindi
        LanguageSetting.KANNADA -> R.string.settings_language_kannada
        LanguageSetting.TAMIL -> R.string.settings_language_tamil
    }
