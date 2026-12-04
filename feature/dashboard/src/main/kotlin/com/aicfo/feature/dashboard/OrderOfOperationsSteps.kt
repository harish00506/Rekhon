package com.aicfo.feature.dashboard

import androidx.compose.runtime.getValue
import com.aicfo.core.designsystem.component.CfoStepStatus
import com.aicfo.domain.engines.orderofoperations.StageStatus

/*
 * How an order-of-operations stage is drawn on the roadmap (Rekhon design; ADR-0083).
 * Changelog: 2026-11-25 — Created (split out of OrderOfOperationsScreen.kt for detekt).
 */

/**
 * Where a stage sits on the roadmap.
 * Result: satisfied → done; action, a choice or a simulator hand-off → the active step (each asks
 * the user to do something now); blocked, skipped or not applicable → waiting.
 * Input:  the receiver. Output: [CfoStepStatus].
 * Changelog: 2026-11-25 — Created.
 */
internal fun StageStatus.stepStatus(): CfoStepStatus =
    when (this) {
        StageStatus.SATISFIED -> CfoStepStatus.DONE
        StageStatus.ACTION, StageStatus.CHOICE, StageStatus.DEFER_TO_SIMULATOR -> CfoStepStatus.ACTIVE
        StageStatus.BLOCKED, StageStatus.SKIPPED, StageStatus.NOT_APPLICABLE -> CfoStepStatus.WAITING
    }
