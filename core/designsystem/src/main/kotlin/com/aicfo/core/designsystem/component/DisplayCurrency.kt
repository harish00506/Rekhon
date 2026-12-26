package com.aicfo.core.designsystem.component

import androidx.compose.runtime.staticCompositionLocalOf
import com.aicfo.core.model.AppCurrency

/**
 * The currency every amount below this point is shown in (ADR-0093).
 *
 * Why:  amounts are drawn in some forty files, and a currency threaded through each would be forty
 *       chances to miss one. It travels the way the privacy blur does, for the same reason, and the
 *       two are provided together in `MainActivity`.
 *       `static` because it changes only when a profile is created, restored or left for the demo.
 * Result: rupees by default, so a preview or a screenshot rendered outside the app is unchanged.
 * Changelog: 2026-12-26 — Created for ADR-0093.
 */
val LocalCurrency = staticCompositionLocalOf { AppCurrency.DEFAULT }
