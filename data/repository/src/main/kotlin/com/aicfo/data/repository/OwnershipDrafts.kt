package com.aicfo.data.repository

import com.aicfo.core.model.Money
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.RenewalKind

/**
 * An item as the user typed it (ADR-0090).
 * Input:  [id] — the item being edited, or `null` for a new one; [label]; [kind];
 *         [purchasedOnIsoDate]; [price]; [lifeMonths]; [warrantyMonths] — `null` for "not known".
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class ItemDraft(
    val id: String? = null,
    val label: String,
    val kind: ItemKind,
    val purchasedOnIsoDate: String,
    val price: Money? = null,
    val lifeMonths: Int? = null,
    val warrantyMonths: Int? = null,
)

/**
 * A service or repair as the user typed it (ADR-0090).
 * Input:  [itemId]; [type]; [onIsoDate]; [cost]; [note] — both `null` when left empty.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class CareDraft(
    val itemId: String,
    val type: CareType,
    val onIsoDate: String,
    val cost: Money? = null,
    val note: String? = null,
)

/**
 * A yearly renewal as the user typed it (ADR-0090).
 * Input:  [id] — the renewal being edited, or `null`; [label]; [kind]; [dueIsoDate]; [cost].
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class RenewalDraft(
    val id: String? = null,
    val label: String,
    val kind: RenewalKind,
    val dueIsoDate: String,
    val cost: Money? = null,
)
