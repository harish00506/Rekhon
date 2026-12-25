package com.aicfo.core.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The app's icons, named for what they mean (Rekhon redesign; ADR-0083).
 *
 * Why:  the design uses one consistent rounded icon family. Naming them by meaning — `Money`, not
 *       `AccountBalanceWallet` — keeps every screen choosing the same glyph for the same idea, and
 *       keeps the icon library a dependency of this module only: features ask for `CfoIcons.Goal`
 *       and never import `material-icons-extended`.
 * What: a closed set of [ImageVector]s from Material's Rounded style.
 * Result: swapping a glyph app-wide is one line here.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *            2026-12-03 — UI audit: the two eye glyphs for the privacy toggle; the unused sparkle
 *            `Assistant` glyph removed.
 *
 * Icons are decoration beside a text label (P-02): none of these carries meaning alone, so they are
 * drawn with a null content description wherever a label sits beside them.
 */
object CfoIcons {
    /** The Home tab. */
    val Home: ImageVector = Icons.Rounded.Home

    /** The Money tab, and accounts in general. */
    val Money: ImageVector = Icons.Rounded.AccountBalanceWallet

    /** The Plan tab — budgets and goals. */
    val Plan: ImageVector = Icons.Rounded.CalendarMonth

    /** The Reports tab — spending by category. */
    val Reports: ImageVector = Icons.Rounded.BarChart

    /** The You tab — settings and privacy. */
    val You: ImageVector = Icons.Rounded.Person

    /** Add / create. */
    val Add: ImageVector = Icons.Rounded.Add

    /** Search. */
    val Search: ImageVector = Icons.Rounded.Search

    /** A bank SMS alert waiting to be confirmed. */
    val Sms: ImageVector = Icons.Rounded.Sms

    /** A credit card or a bill. */
    val Card: ImageVector = Icons.Rounded.CreditCard

    /** A transaction or a receipt. */
    val Receipt: ImageVector = Icons.AutoMirrored.Rounded.ReceiptLong

    /** The camera / receipt scanner. */
    val Camera: ImageVector = Icons.Rounded.PhotoCamera

    /** A savings goal. */
    val Goal: ImageVector = Icons.Rounded.Flag

    /** Savings and the emergency fund jar. */
    val Savings: ImageVector = Icons.Rounded.Savings

    /** Safety, privacy, the emergency cushion. */
    val Shield: ImageVector = Icons.Rounded.Shield

    /** The app lock. */
    val Lock: ImageVector = Icons.Rounded.Lock

    /** Settings. */
    val Settings: ImageVector = Icons.Rounded.Settings

    /** Investments and growth. */
    val Growth: ImageVector = Icons.AutoMirrored.Rounded.TrendingUp

    /** Holdings / market prices. */
    val Chart: ImageVector = Icons.AutoMirrored.Rounded.ShowChart

    /** Asset allocation. */
    val Allocation: ImageVector = Icons.Rounded.PieChart

    /** The purchase advisor and simulators — "can I afford it?". */
    val Calculator: ImageVector = Icons.Rounded.Calculate

    /** A bank account. */
    val Bank: ImageVector = Icons.Rounded.AccountBalance

    /** Vehicles. */
    val Vehicle: ImageVector = Icons.Rounded.DirectionsCar

    /** Categories. */
    val Category: ImageVector = Icons.Rounded.Category

    /** A merchant. */
    val Merchant: ImageVector = Icons.Rounded.Storefront

    /** An insight or an opportunity. */
    val Insight: ImageVector = Icons.Rounded.Lightbulb

    /** Appearance / the accent colour. */
    val Palette: ImageVector = Icons.Rounded.Palette

    /** The app's language. */
    val Language: ImageVector = Icons.Rounded.Language

    /** The encrypted backup. */
    val Backup: ImageVector = Icons.Rounded.Backup

    /** Confirm. */
    val Check: ImageVector = Icons.Rounded.Check

    /** Erase everything — the one destructive destination. */
    val Erase: ImageVector = Icons.Rounded.DeleteForever

    /** Dismiss. */
    val Close: ImageVector = Icons.Rounded.Close

    /** The top bar's way back. */
    val Back: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack

    /** Delete one PIN digit. */
    val Backspace: ImageVector = Icons.AutoMirrored.Rounded.Backspace

    /** Biometric unlock. */
    val Fingerprint: ImageVector = Icons.Rounded.Fingerprint

    /** Send a chat message. */
    val Send: ImageVector = Icons.AutoMirrored.Rounded.Send

    /** A row that opens something. */
    val Chevron: ImageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight

    /** Something to weigh up before going on: a verdict of "a stretch" (screen review 2026-12-24). */
    val Caution: ImageVector = Icons.Rounded.PriorityHigh

    /** A row's overflow menu — the actions that do not each deserve a button (ADR-0085). */
    val More: ImageVector = Icons.Rounded.MoreVert

    /**
     * The privacy toggle while amounts are on screen: an open eye. It replaces the magnifying glass
     * the toggle used to draw, which read as search (UI audit 2026-12-03).
     */
    val AmountsVisible: ImageVector = Icons.Rounded.Visibility

    /** The privacy toggle while amounts are masked: a struck-through eye. */
    val AmountsHidden: ImageVector = Icons.Rounded.VisibilityOff
}
