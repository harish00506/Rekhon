package com.aicfo.feature.accounts

import androidx.compose.ui.graphics.vector.ImageVector
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.model.AccountType

/**
 * The icon tile each kind of account shows (Rekhon redesign; ADR-0083).
 * Why:    the design's Money tab leads every account row with a glyph for its kind, which is what
 *         makes a list of eleven account types scannable. A `when` over the enum means a new
 *         account type fails to compile until it has been given one.
 * Result: the glyph. Input: the receiver. Output: [ImageVector].
 * Changelog: 2026-11-25 — Created.
 */
internal fun AccountType.icon(): ImageVector =
    when (this) {
        AccountType.BANK -> CfoIcons.Bank
        AccountType.CASH -> CfoIcons.Money
        AccountType.CREDIT_CARD -> CfoIcons.Card
        AccountType.LOAN -> CfoIcons.Receipt
        AccountType.INVESTMENT -> CfoIcons.Growth
        AccountType.GOLD -> CfoIcons.Savings
        AccountType.CRYPTO -> CfoIcons.Chart
        AccountType.PROPERTY -> CfoIcons.Home
        AccountType.VEHICLE -> CfoIcons.Vehicle
        AccountType.RECEIVABLE -> CfoIcons.Growth
        AccountType.PAYABLE -> CfoIcons.Receipt
    }
