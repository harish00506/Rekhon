package com.aicfo.data.repository

/**
 * The things a single tap can delete or dismiss and the app-level Undo can put back (ADR-0091).
 *
 * Why:  the screen that deletes and the snackbar that offers Undo are in different modules, so what
 *       was deleted has to travel between them as a value.
 * What: one member per kind. Transactions are absent on purpose: their list has its own Undo, which
 *       also handles several rows and both legs of a transfer (FR-TXN-008).
 * Result: `DeletedItemRepository` picks the row to restore; the snackbar picks its words.
 * Changelog: 2026-12-24 — Created (ADR-0091); the two dismissals added the same day.
 */
enum class DeletedItemKind {
    /** A bank, cash, card, loan or investment account. */
    ACCOUNT,

    /** A savings goal. */
    GOAL,

    /** An investment holding, with the lots deleted along with it. */
    HOLDING,

    /** One category's monthly budget. */
    BUDGET,

    /** A bank-alert draft the user dismissed; undoing it makes the draft wait for a decision again. */
    SMS_DRAFT,

    /** A "looks like a repeat" proposal the user rejected; undoing it lets the app propose it again. */
    RECURRING_SUGGESTION,
}
