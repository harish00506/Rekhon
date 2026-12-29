package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.datastore.ConsentState
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.core.model.EmergencyCoverChoice
import kotlinx.coroutines.flow.first

/*
 * What the archive takes from the settings store and gives back to it (ADR-0061, ADR-0093, ADR-0094).
 *
 * Why:  settings live in Proto DataStore, not in the database, so none of this is a table read or a
 *       table insert. Moved out of `ArchiveRepository.kt` on 2026-12-29, which was over 500 lines.
 */

/**
 * Reads the choice for an export.
 * Why:    `null`, not the defaults, when there is no choice of the user's to read: the demo's belongs to
 *         the demo, and a restore of `null` changes nothing.
 * Result: the record, or `null`. Input: the receiver; [profileId]. Output: [EmergencyCoverRecord]?.
 * Changelog: 2026-12-29 — Created.
 */
internal suspend fun SettingsStore?.coverRecord(profileId: String): EmergencyCoverRecord? {
    if (this == null || profileId == DemoModeRepository.DEMO_PROFILE_ID) return null
    val choice = (observe().first() as? Ok)?.value?.emergencyCover ?: return null
    return EmergencyCoverRecord(choice.subscriptions, choice.wants, choice.investments)
}

/**
 * Puts back everything a restore owes the settings store.
 * Result: `Ok`, or the first failure. Input: the receiver; [archive]; [profileId].
 * Output: `Result<Unit, AppError>`. Changelog: 2026-12-29 — Created.
 */
internal suspend fun SettingsStore?.restoreFrom(
    archive: CfoArchive,
    profileId: String,
): Result<Unit, AppError> = restoreCurrency(archive, profileId).flatMap { restoreCover(archive, profileId) }

/**
 * Puts the emergency-fund choice back (ADR-0094).
 * Why:    an archive from before the choice was carried has none, and saying nothing is not the same as
 *         choosing the defaults, so the phone keeps what it has.
 * Result: `Ok`, or the settings store's failure. Input: the receiver; [archive]; [profileId].
 * Output: `Result<Unit, AppError>`. Changelog: 2026-12-29 — Created.
 */
private suspend fun SettingsStore?.restoreCover(
    archive: CfoArchive,
    profileId: String,
): Result<Unit, AppError> {
    val saved = archive.emergencyCover
    return if (this == null || saved == null || profileId == DemoModeRepository.DEMO_PROFILE_ID) {
        Ok(Unit)
    } else {
        setEmergencyCover(EmergencyCoverChoice(saved.subscriptions, saved.wants, saved.investments))
    }
}

/**
 * Shows the restored amounts in the currency they were saved in (ADR-0093).
 * Why:    the currency on screen comes from settings, which an archive does not carry. Without
 *         this, a dollar backup restored on a phone set up in rupees would show $500 as ₹500.
 *         Not for the demo, whose currency is fixed.
 * Result: `Ok`, or the settings store's failure, so a wrong label is never reported as a success.
 * Input:  the receiver; [archive]; [profileId]. Output: `Result<Unit, AppError>`.
 * Changelog: 2026-12-26 — Created.
 */
private suspend fun SettingsStore?.restoreCurrency(
    archive: CfoArchive,
    profileId: String,
): Result<Unit, AppError> {
    val code = archive.profiles.firstOrNull()?.currencyCode
    return if (this == null || code == null || profileId == DemoModeRepository.DEMO_PROFILE_ID) {
        Ok(Unit)
    } else {
        setCurrencyCode(code)
    }
}

/**
 * Turns the consent ledger into the export's rows (issue 11.5; §32, DPDP).
 *
 * Why:  the ledger holds a row only for a feature somebody has answered for, and the export must
 *       list **every** feature regardless — "never asked" is a fact about the user's choices, and a
 *       record showing only the answered ones would read as a shorter list of permissions than the
 *       app actually has. That is the exact shape of the vacuous test issue 11.3 was caught on, so
 *       this iterates `ConsentFeature.entries` rather than the map.
 * What: one row per declared feature, filling absences with `NOT_GRANTED` and inventing no dates.
 * Result: a complete, ordered account of the app's permissions.
 * Input:  the receiver — what the ledger has recorded, which is empty on a fresh install.
 * Output: one [ConsentRecord] per [ConsentFeature], in the enum's own order.
 * Changelog: 2026-10-01 — Created for issue 11.5.
 */
internal fun Map<ConsentFeature, ConsentState>.toConsentRecords(): List<ConsentRecord> =
    ConsentFeature.entries.map { feature ->
        val state = this[feature] ?: ConsentState.NOT_GRANTED
        ConsentRecord(
            featureId = feature.id,
            granted = state.granted,
            grantedAtUtcMillis = state.grantedAtUtcMillis,
            revokedAtUtcMillis = state.revokedAtUtcMillis,
        )
    }
