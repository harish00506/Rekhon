package com.aicfo.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoHeroSecondaryButton
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.component.CfoSectionHeader
import com.aicfo.core.designsystem.component.CfoStatusPill
import com.aicfo.core.designsystem.component.CfoTonalButton
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoHeroAmountTextStyle
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.designsystem.theme.accent.AccentPalette
import com.aicfo.core.designsystem.theme.accent.HexColor
import com.aicfo.core.model.Money
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the Rekhon components and the user-chosen accent (ADR-0083).
 *
 * Why:  the accent is now the user's, so "it looks right in mint" is one render of thousands. These
 *       renders show the same hero card, buttons and progress bars in the default mint, in dark
 *       mode, and in two hex codes picked to be awkward — a bright yellow (light fill, needs ink
 *       text and a much darker readable variant) and a deep violet (dark fill, needs white text).
 *       `AccentPaletteTest` proves the contrast numerically; these let a person see it.
 * What: one gallery, five configurations.
 * Result: a visual diff fails when a token, a component or the accent derivation changes.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 */
class RekhonComponentsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: default mint, light. Output: the design as drawn. */
    @Test
    fun rekhon_light() {
        paparazzi.snapshot { Gallery(darkTheme = false, accent = AccentPalette.DEFAULT) }
    }

    /** Input: default mint, dark. Output: the dark counterpart the design did not draw. */
    @Test
    fun rekhon_dark() {
        paparazzi.snapshot { Gallery(darkTheme = true, accent = AccentPalette.DEFAULT) }
    }

    /** Input: a user hex `#FACC15` (bright yellow). Output: ink on the fill, dark readable variant. */
    @Test
    fun rekhon_customAccent_yellow() {
        paparazzi.snapshot { Gallery(darkTheme = false, accent = HexColor(0xFACC15)) }
    }

    /** Input: a user hex `#6D28D9` (deep violet). Output: white on the fill. */
    @Test
    fun rekhon_customAccent_violet() {
        paparazzi.snapshot { Gallery(darkTheme = false, accent = HexColor(0x6D28D9)) }
    }

    /** Input: the gallery at 200% font. Output: the accessibility case the DoD asks for. */
    @Test
    fun rekhon_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = 2.0f))
        paparazzi.snapshot { Gallery(darkTheme = false, accent = AccentPalette.DEFAULT) }
    }

    /**
     * The Rekhon components in one frame.
     * Result: the composition. Input: [darkTheme], [accent]. Output: the rendered gallery.
     */
    @Composable
    private fun Gallery(
        darkTheme: Boolean,
        accent: HexColor,
    ) {
        CfoTheme(darkTheme = darkTheme, accent = accent) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(CfoDimens.spaceLg),
                    verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
                ) {
                    Hero()
                    CfoSectionHeader(title = "Needs you", actionLabel = "See all", onAction = {})
                    CfoCard {
                        CfoListRow(
                            title = "Confirm 3 SMS entries",
                            supporting = "From bank SMS alerts",
                            leadingIcon = CfoIcons.Sms,
                        )
                        CfoTonalButton(text = "Looks right", onClick = {}, modifier = Modifier.fillMaxWidth())
                    }
                    Budget()
                    CfoButton(text = "Save transaction", onClick = {}, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    /** The hero card. Result: the composition. Input: none. Output: the rendered card. */
    @Composable
    private fun Hero() {
        CfoHeroCard(label = "Safe to spend") {
            CfoAmountText(
                amount = Money(11_640_00L),
                showSign = false,
                style = CfoHeroAmountTextStyle,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(text = "₹1,290 a day for 9 days", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
                CfoButton(text = "Can I afford it?", onClick = {})
                CfoHeroSecondaryButton(text = "Ask Rekhon", onClick = {})
            }
        }
    }

    /** A budget card. Result: the composition. Input: none. Output: the rendered card. */
    @Composable
    private fun Budget() {
        CfoCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "Dining out", style = MaterialTheme.typography.titleSmall)
                CfoStatusPill(text = "On track", tone = CfoTone.ACCENT)
            }
            CfoProgressBar(fraction = 0.52f, contentDescription = "52% spent")
            Row(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
                CfoStatusPill(text = "Tight", tone = CfoTone.WARNING)
                CfoStatusPill(text = "Over", tone = CfoTone.NEGATIVE)
                CfoStatusPill(text = "Fixed", tone = CfoTone.NEUTRAL)
            }
        }
    }
}
