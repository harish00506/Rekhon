package com.aicfo.feature.owned

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.model.DateFormatter
import com.aicfo.data.repository.CareEntry
import com.aicfo.domain.engines.ownership.ItemAssessment
import com.aicfo.domain.engines.ownership.RenewalAssessment
import com.aicfo.domain.engines.ownership.RepairVerdict
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.LifeStage
import com.aicfo.domain.engines.ownership.types.RenewalKind
import com.aicfo.domain.engines.ownership.types.RepairAdvice

// The engines' answers as sentences (ADR-0090; §21.6, P-02).
//
// Why:  every word is a resource and every figure is an engine's; this file only joins them, and
//       every amount passes the privacy blur.
// Changelog: 2026-12-23 — Created for ADR-0090.

/** Result: "3 years 1 month", dropping an empty half. Input: [months]. */
@Composable
internal fun duration(months: Int): String {
    val years = months / MONTHS_PER_YEAR
    val rest = months % MONTHS_PER_YEAR
    val yearWords = pluralStringResource(R.plurals.owned_years, years, years)
    val monthWords = pluralStringResource(R.plurals.owned_months, rest, rest)
    return when {
        years == 0 -> monthWords
        rest == 0 -> yearWords
        else -> "$yearWords $monthWords"
    }
}

/** Result: the kind, the day it was bought and what it cost, if known. Input: [answer]. */
@Composable
internal fun boughtLine(answer: ItemAssessment): String {
    val kind = stringResource(answer.item.kind.label())
    val day = DateFormatter.day(answer.item.purchasedOnIsoDate)
    val price = answer.item.price?.let { maskedWholeAmount(it) }
    return if (price == null) {
        stringResource(R.string.owned_bought, kind, day)
    } else {
        stringResource(R.string.owned_bought_price, kind, day, price)
    }
}

/** Result: the age against the life used, saying whose figure the life is. Input: [answer]. */
@Composable
internal fun ageLine(answer: ItemAssessment): String =
    stringResource(
        if (answer.lifeIsUsual) R.string.owned_age_usual else R.string.owned_age_own,
        duration(answer.ageMonths),
        duration(answer.lifeMonths),
    )

/** Result: what to do about its age, or `null` while there is nothing to do. Input: [answer]. */
@Composable
internal fun stageLine(answer: ItemAssessment): String? {
    val end = DateFormatter.day(answer.endOfLifeIsoDate)
    val aside = answer.setAsideMonthly?.let { maskedWholeAmount(it) }
    return when {
        answer.stage == LifeStage.GOOD -> null
        answer.stage == LifeStage.PAST_LIFE -> stringResource(R.string.owned_past_life)
        aside == null -> stringResource(R.string.owned_plan_ahead, end)
        else -> stringResource(R.string.owned_set_aside, aside, end)
    }
}

/** Result: the advice with both figures compared. Input: [verdict]. */
@Composable
internal fun verdictLine(verdict: RepairVerdict): String {
    val spend = maskedWholeAmount(verdict.spend)
    val limit = verdict.limit?.let { maskedWholeAmount(it) }.orEmpty()
    return when (verdict.advice) {
        RepairAdvice.CLAIM_WARRANTY -> stringResource(R.string.owned_verdict_warranty)
        RepairAdvice.REPAIR -> stringResource(R.string.owned_verdict_repair, spend, limit)
        RepairAdvice.REPLACE -> stringResource(R.string.owned_verdict_replace, spend, limit)
        RepairAdvice.NEEDS_PRICE -> stringResource(R.string.owned_verdict_needs_price)
    }
}

/** Result: when it renews, or how late it is. Input: [answer]. */
@Composable
internal fun renewalLine(answer: RenewalAssessment): String {
    val day = DateFormatter.day(answer.renewal.dueIsoDate)
    val days = kotlin.math.abs(answer.daysAway)
    return when {
        answer.daysAway < 0 -> pluralStringResource(R.plurals.owned_renewal_late, days, day, days)
        answer.daysAway == 0 -> stringResource(R.string.owned_renewal_today)
        else -> pluralStringResource(R.plurals.owned_renewal_in, days, day, days)
    }
}

/** Result: one history line. Input: [entry]. */
@Composable
internal fun careLine(entry: CareEntry): String {
    val type = stringResource(entry.record.type.label())
    val cost = entry.record.cost?.let { maskedWholeAmount(it) }
    return listOfNotNull(type, cost, entry.note).joinToString(" · ")
}

/** Result: the word for a kind of upkeep. */
@StringRes
internal fun CareType.label(): Int =
    when (this) {
        CareType.SERVICE -> R.string.owned_care_service
        CareType.REPAIR -> R.string.owned_care_repair
    }

/** Result: the word for a kind of renewal. */
@StringRes
internal fun RenewalKind.label(): Int =
    when (this) {
        RenewalKind.DOMAIN -> R.string.owned_renewal_domain
        RenewalKind.HOSTING -> R.string.owned_renewal_hosting
        RenewalKind.SOFTWARE -> R.string.owned_renewal_software
        RenewalKind.MEMBERSHIP -> R.string.owned_renewal_membership
        RenewalKind.MAINTENANCE_CONTRACT -> R.string.owned_renewal_contract
        RenewalKind.OTHER -> R.string.owned_kind_other
    }

/** Result: the word for a kind of thing. */
@StringRes
internal fun ItemKind.label(): Int = KIND_LABELS.getValue(this)

/** Every kind's word; `OwnedWordsTest` holds it to the whole enum. */
internal val KIND_LABELS: Map<ItemKind, Int> =
    mapOf(
        ItemKind.PHONE to R.string.owned_kind_phone,
        ItemKind.LAPTOP to R.string.owned_kind_laptop,
        ItemKind.TABLET to R.string.owned_kind_tablet,
        ItemKind.HEADPHONES to R.string.owned_kind_headphones,
        ItemKind.SMARTWATCH to R.string.owned_kind_smartwatch,
        ItemKind.TV to R.string.owned_kind_tv,
        ItemKind.CAMERA to R.string.owned_kind_camera,
        ItemKind.PRINTER to R.string.owned_kind_printer,
        ItemKind.ROUTER to R.string.owned_kind_router,
        ItemKind.AC to R.string.owned_kind_ac,
        ItemKind.REFRIGERATOR to R.string.owned_kind_refrigerator,
        ItemKind.WASHING_MACHINE to R.string.owned_kind_washing_machine,
        ItemKind.WATER_PURIFIER to R.string.owned_kind_water_purifier,
        ItemKind.GEYSER to R.string.owned_kind_geyser,
        ItemKind.KITCHEN_APPLIANCE to R.string.owned_kind_kitchen,
        ItemKind.FURNITURE to R.string.owned_kind_furniture,
        ItemKind.BICYCLE to R.string.owned_kind_bicycle,
        ItemKind.OTHER to R.string.owned_kind_other,
    )

private const val MONTHS_PER_YEAR = 12
