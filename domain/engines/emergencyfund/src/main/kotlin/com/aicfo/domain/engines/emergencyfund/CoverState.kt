package com.aicfo.domain.engines.emergencyfund

/** Whether a [CoverLine] is in the total. Changelog: 2026-12-28 — Created for ADR-0094. */
enum class CoverState {
    /** Added to the month of cover. */
    COUNTED,

    /** Measured, but the user has left it out. */
    LEFT_OUT,

    /**
     * Not added, because the needs figure is estimated from the income given at setup and stands for the
     * whole month: adding the rent bill to it would count the rent twice.
     */
    INSIDE_NEEDS,

    /**
     * Not added, because too few full months are recorded to say what is usual. Different from ₹0, which
     * would claim the user spends nothing on it (P-03).
     */
    NOT_MEASURED,
}
