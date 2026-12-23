package com.aicfo.domain.engines.insight

import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money

/**
 * What the things a household owns are asking for (ADR-0090; §7.2).
 * Why:    grouped so [InsightInput] gains one field, not three.
 * Input:  [agedItems] — past their life; [services] — due or overdue; [renewals] — due soon or
 *         overdue. The caller has already dropped the rest.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class HouseholdSignals(
    val agedItems: List<AgedItemSignal> = emptyList(),
    val services: List<ServiceSignal> = emptyList(),
    val renewals: List<RenewalSignal> = emptyList(),
)

/** An item past its life. Input: [itemId]; [label]; [endOfLifeIsoDate]; [provenance] — AI-OWN's. */
data class AgedItemSignal(
    val itemId: String,
    val label: String,
    val endOfLifeIsoDate: String,
    val provenance: EngineProvenance,
)

/** A service to book. Input: [itemId]; [label]; [dueIsoDate]; [low]..[high]; [provenance] — AI-APP's. */
data class ServiceSignal(
    val itemId: String,
    val label: String,
    val dueIsoDate: String,
    val low: Money,
    val high: Money,
    val provenance: EngineProvenance,
)

/**
 * A yearly renewal. Input: [renewalId]; [label]; [dueIsoDate]; [cost] — or `null`; [provenance];
 * [daysLate] — `null` until the date has passed.
 */
data class RenewalSignal(
    val renewalId: String,
    val label: String,
    val dueIsoDate: String,
    val cost: Money?,
    val provenance: EngineProvenance,
    val daysLate: Int? = null,
)
