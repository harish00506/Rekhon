package com.aicfo.feature.transactions

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.data.repository.SmsAccess
import com.aicfo.data.repository.SmsDraft
import com.aicfo.domain.engines.sms.SmsDirection
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * Screenshot tests for the SMS drafts screen — light, dark and 200% font (ADR-0082; §18, §23).
 *
 * Why:  reading bank alerts is the app's one opt-in inbox feature (P-01), and two things on this
 *       screen are the whole reason it is safe: nothing is a transaction until the user accepts it,
 *       and a draft the parser was unsure of is marked rather than quietly accepted at the same
 *       weight as a confident one. Both are visual distinctions. The screen also has to render the
 *       *ungranted* state honestly — explaining what consent would buy rather than showing an empty
 *       list that looks like a feature which does not work.
 * What: pending drafts including a low-confidence one, and the state before consent is given.
 * Result: a visual diff fails the build when a draft row, its confidence marking or the consent
 *         explanation move unintentionally, and `docs/screens/SCREENS.md` has a current picture.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 */
class SmsDraftsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: two pending drafts, one of them uncertain. Output: records/verifies the baseline. */
    @Test
    fun drafts_light() {
        paparazzi.snapshot { Screen(granted(), darkTheme = false) }
    }

    /** Input: the same drafts in dark mode. Output: proves the low-confidence marking survives it. */
    @Test
    fun drafts_dark() {
        paparazzi.snapshot { Screen(granted(), darkTheme = true) }
    }

    /**
     * Input:  the same drafts at a 2x font scale.
     * Output: the accessibility case §21.5 asks for — a draft row carries a sender, an amount, a
     *         counterparty and an account tail.
     */
    @Test
    fun drafts_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(granted(), darkTheme = false) }
    }

    /**
     * Input:  the 2x font scale on a screen tall enough to reach the drafts themselves.
     * Output: a whole draft card: both answers readable, wrapped rather than squeezed side by side.
     * Changelog: 2026-12-27 — Created.
     */
    @Test
    fun draftCards_largeFont() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE, screenHeight = TALL_SCREEN),
        )
        paparazzi.snapshot { Screen(granted(), darkTheme = false) }
    }

    /**
     * Input:  a profile that has not consented to SMS reading.
     * Output: the default P-01 requires — off, with the offer explained. This is the state every
     *         install starts in and most stay in, so it is the screen most users will ever see.
     */
    @Test
    fun notConsented_light() {
        paparazzi.snapshot { Screen(SmsDraftsUiState(access = SmsAccess()), darkTheme = false) }
    }

    /**
     * Two pending drafts parsed from bank alerts, one below the confidence bar.
     * Result: the state. Input: none. Output: [SmsDraftsUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun granted(): SmsDraftsUiState =
        SmsDraftsUiState(
            access = SmsAccess(consentGranted = true, permissionGranted = true),
            drafts =
                listOf(
                    draft(),
                    draft(
                        id = "d2",
                        amount = Money(4_999_00L),
                        counterparty = null,
                        isLowConfidence = true,
                    ),
                ),
            accounts = listOf(account()),
            selectedAccountId = "account:1",
        )

    /**
     * Result: one pending draft, the fixture `SmsDraftsViewModelTest` uses.
     * Input:  [id]; [direction]; [amount]; [counterparty]; [isLowConfidence]. Output: [SmsDraft].
     */
    private fun draft(
        id: String = "d1",
        direction: SmsDirection = SmsDirection.DEBIT,
        amount: Money = Money(1_250_00L),
        counterparty: String? = "SWIGGY",
        isLowConfidence: Boolean = false,
    ): SmsDraft =
        SmsDraft(
            id = id,
            sender = "VM-HDFCBK",
            amount = amount,
            direction = direction,
            bookedOn = LocalDate.of(2026, 8, 7),
            counterparty = counterparty,
            accountTail = "4521",
            confidenceBps = if (isLowConfidence) 5_500 else 9_000,
            isLowConfidence = isLowConfidence,
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `SmsDraftsContent` applies its own (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: SmsDraftsUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                SmsDraftsContent(
                    uiState = uiState,
                    onEvent = {},
                    onDone = {},
                    access = SmsAccessActions(onRequestPermission = {}),
                )
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** Pixels: tall enough to show the queue's cards under its header. */
        const val TALL_SCREEN = 5_000
    }
}
