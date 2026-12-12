package com.aicfo.core.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.House
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * One glyph per spending category, so a category is found by its picture, not by reading
 * (2026-12-11; FR-TXN-002).
 *
 * Why:  the add screen showed each category as its initial letter, and "F" for Fuel says nothing
 *       you can spot at a glance. Payment apps put a picture on every category because recognising a
 *       shape is faster than reading a word (recognition over recall). Kept apart from [CfoIcons]
 *       because this is a family of its own — one per `category_defaults` row in
 *       `ai/knowledge/classification-kb.json` plus a few common user-made ones — and for the same
 *       reason [CfoIcons] exists: features name a meaning, and only this module imports
 *       `material-icons-extended`.
 * What: Material Rounded glyphs, named for the category they stand for.
 * Result: a feature maps a category to one of these; which category gets which is its decision.
 * Changelog: 2026-12-11 — Created.
 *
 * Icons stay decoration beside the category's name (P-02); none is ever shown without it.
 */
object CfoCategoryIcons {
    /** Rent and housing. */
    val Rent: ImageVector = Icons.Rounded.House

    /** Groceries. */
    val Groceries: ImageVector = Icons.Rounded.ShoppingCart

    /** Electricity, water, gas and other bills. */
    val Utilities: ImageVector = Icons.Rounded.Bolt

    /** Petrol, diesel, CNG. */
    val Fuel: ImageVector = Icons.Rounded.LocalGasStation

    /** Cabs, autos, buses, metro, trains. */
    val Transport: ImageVector = Icons.Rounded.DirectionsBus

    /** Doctors, medicines, hospitals. */
    val Health: ImageVector = Icons.Rounded.LocalHospital

    /** Insurance premiums. */
    val Insurance: ImageVector = Icons.Rounded.HealthAndSafety

    /** School and college fees, courses. */
    val Education: ImageVector = Icons.Rounded.School

    /** Restaurants, food delivery, cafés. */
    val Dining: ImageVector = Icons.Rounded.Restaurant

    /** Clothes and general shopping. */
    val Shopping: ImageVector = Icons.Rounded.ShoppingBag

    /** Films, events, games. */
    val Entertainment: ImageVector = Icons.Rounded.Movie

    /** Trips, flights, hotels. */
    val Travel: ImageVector = Icons.Rounded.Flight

    /** Streaming and other recurring services. */
    val Subscriptions: ImageVector = Icons.Rounded.Subscriptions

    /** SIPs, FDs, stocks. */
    val Investment: ImageVector = Icons.AutoMirrored.Rounded.TrendingUp

    /** Loan EMIs and card repayments. */
    val Emi: ImageVector = Icons.Rounded.Payments

    /** Mobile and internet recharges (a common user-made category). */
    val Recharge: ImageVector = Icons.Rounded.PhoneAndroid

    /** Gifts and donations (a common user-made category). */
    val Gifts: ImageVector = Icons.Rounded.CardGiftcard

    /** Salon, grooming, personal care (a common user-made category). */
    val PersonalCare: ImageVector = Icons.Rounded.Spa
}
