package com.aicfo.feature.tax

import androidx.annotation.StringRes
import com.aicfo.domain.engines.tax.LimitationKind
import com.aicfo.domain.engines.tax.Regime

/**
 * Words for the engine's closed sets (§21.6 — the engine emits keys, the screen owns sentences).
 *
 * Why:  AI-TAX returns enums, never prose, so the translation of each lives in one place and a new
 *       member fails to compile here rather than showing a raw key to a user.
 * What: a string resource per field, regime and limitation; basis points as percent digits.
 * Result: every engine value has exactly one user-visible wording, in four languages.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
internal object TaxLabels {
    private const val BPS_PER_PERCENT = 100
    private const val TENTHS = 10

    /** Result: the form label for [field]. Input: [field]. Output: a string resource id. */
    @StringRes
    fun field(field: TaxField): Int =
        when (field) {
            TaxField.SALARY -> R.string.tax_field_salary
            TaxField.SECTION_80C -> R.string.tax_field_80c
            TaxField.SECTION_80CCD_1B -> R.string.tax_field_80ccd1b
            TaxField.SECTION_80D -> R.string.tax_field_80d
            TaxField.HOME_LOAN_INTEREST -> R.string.tax_field_home_loan
            TaxField.HRA_EXEMPT -> R.string.tax_field_hra
        }

    /** Result: the regime's name. Input: [regime]. Output: a string resource id. */
    @StringRes
    fun regime(regime: Regime): Int =
        when (regime) {
            Regime.OLD -> R.string.tax_regime_old
            Regime.NEW -> R.string.tax_regime_new
        }

    /** Result: the sentence for what was left out. Input: [kind]. Output: a string resource id. */
    @StringRes
    fun limitation(kind: LimitationKind): Int =
        when (kind) {
            LimitationKind.SURCHARGE_NOT_MODELLED -> R.string.tax_limit_surcharge
            LimitationKind.PROPERTY_GAINS_NOT_MODELLED -> R.string.tax_limit_property
            LimitationKind.HRA_TAKEN_AS_GIVEN -> R.string.tax_limit_hra
        }

    /**
     * Result: a rate in basis points as percent digits — 3,000 → "30", 1,050 → "10.5", 0 → "0".
     * Input:  [bps] — zero or more (MNY-002). Output: the digits; the resource adds "%".
     */
    fun percentText(bps: Int): String {
        val whole = bps / BPS_PER_PERCENT
        val fraction = bps % BPS_PER_PERCENT
        return when {
            fraction == 0 -> whole.toString()
            fraction % TENTHS == 0 -> "$whole.${fraction / TENTHS}"
            else -> "$whole.${fraction.toString().padStart(2, '0')}"
        }
    }
}
