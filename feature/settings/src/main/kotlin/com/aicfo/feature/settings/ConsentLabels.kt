package com.aicfo.feature.settings

import com.aicfo.core.datastore.ConsentFeature

/**
 * The string each consent is labelled with.
 * Why:    a `when` rather than a map, so adding a `ConsentFeature` fails to compile until somebody
 *         writes its label — a consent shown with a blank name is one nobody can make a decision
 *         about (P-01).
 * Result: the label's resource id. Input: the receiver. Output: the id.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 */
internal fun ConsentFeature.label(): Int =
    when (this) {
        ConsentFeature.SMS_PARSING -> R.string.consent_sms_parsing
        ConsentFeature.MARKET_DATA -> R.string.consent_market_data
        ConsentFeature.CLOUD_LLM -> R.string.consent_cloud_llm
        ConsentFeature.CLOUD_BACKUP -> R.string.consent_cloud_backup
        ConsentFeature.ACCOUNT_AGGREGATOR -> R.string.consent_account_aggregator
    }
