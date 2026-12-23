package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.database.entity.ApplianceEntity
import com.aicfo.core.database.entity.ApplianceServiceEntity
import com.aicfo.core.database.entity.YearlyRenewalEntity

/**
 * Turns what was typed into rows (ADR-0090).
 * Why:    split from [StoredOwnershipRepository], which decides whether a row may be stored.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 * Input:  [clock] — for the row's timestamps; [idGenerator] — for a new row's id.
 */
internal class OwnershipRows(
    private val clock: Clock,
    private val idGenerator: IdGenerator,
) {
    /** Result: the row for [draft], keeping what the form does not show. Input: [existing]; [profileId]. */
    fun item(
        draft: ItemDraft,
        existing: ApplianceEntity?,
        profileId: String,
    ): ApplianceEntity {
        val now = clock.nowUtcMillis()
        val base =
            existing ?: ApplianceEntity(
                id = idGenerator.newId("item"),
                profileId = profileId,
                label = draft.label,
                applianceClass = draft.kind.name,
                purchasedOnIsoDate = draft.purchasedOnIsoDate,
                createdAtUtcMillis = now,
                updatedAtUtcMillis = now,
            )
        return base.copy(
            label = draft.label.trim(),
            applianceClass = draft.kind.name,
            purchasedOnIsoDate = draft.purchasedOnIsoDate,
            purchasePriceMinor = draft.price?.minor,
            lifeMonths = draft.lifeMonths,
            warrantyMonths = draft.warrantyMonths,
            updatedAtUtcMillis = now,
        )
    }

    /** Result: the row for a service or repair. Input: [draft]; [profileId]. */
    fun care(
        draft: CareDraft,
        profileId: String,
    ): ApplianceServiceEntity {
        val now = clock.nowUtcMillis()
        return ApplianceServiceEntity(
            id = idGenerator.newId("care"),
            profileId = profileId,
            applianceId = draft.itemId,
            servicedIsoDate = draft.onIsoDate,
            costMinor = draft.cost?.minor,
            careType = draft.type.name,
            note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
            createdAtUtcMillis = now,
            updatedAtUtcMillis = now,
        )
    }

    /** Result: the row for a renewal. Input: [draft]; [existing]; [profileId]. */
    fun renewal(
        draft: RenewalDraft,
        existing: YearlyRenewalEntity?,
        profileId: String,
    ): YearlyRenewalEntity {
        val now = clock.nowUtcMillis()
        return YearlyRenewalEntity(
            id = existing?.id ?: idGenerator.newId("renewal"),
            profileId = profileId,
            label = draft.label.trim(),
            kind = draft.kind.name,
            dueIsoDate = draft.dueIsoDate,
            costMinor = draft.cost?.minor,
            createdAtUtcMillis = existing?.createdAtUtcMillis ?: now,
            updatedAtUtcMillis = now,
        )
    }
}
