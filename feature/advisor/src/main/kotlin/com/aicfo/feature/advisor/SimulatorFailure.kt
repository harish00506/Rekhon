package com.aicfo.feature.advisor

/**
 * Which part of the simulators screen failed.
 * Why:    a failure was recorded and never shown. The message belongs beside the button that was
 *         tapped, so the screen has to know which one.
 * Result: one member per place a message appears. Changelog: 2026-12-25 — Created.
 */
enum class SimulatorFailure {
    /** The debts could not be read, so neither question can be asked. */
    DEBTS,

    /** The prepay-or-invest comparison failed. */
    PREPAY,

    /** The payoff comparison failed. */
    PAYOFF,
}
