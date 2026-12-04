package com.aicfo.feature.dashboard

import com.aicfo.core.designsystem.component.CfoStepStatus
import com.aicfo.domain.engines.orderofoperations.StageStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The roadmap marker for each stage status (Rekhon redesign; ADR-0083).
 * Why:  pins the mapping so a new engine status cannot silently draw as "done".
 * Result: every status is mapped as intended. Changelog: 2026-11-25 — Created.
 */
class StageStepStatusTest {
    /** Input: each status. Output: its marker. */
    @Test
    fun `every stage status maps to a marker`() {
        assertEquals(CfoStepStatus.DONE, StageStatus.SATISFIED.stepStatus())
        assertEquals(CfoStepStatus.ACTIVE, StageStatus.ACTION.stepStatus())
        assertEquals(CfoStepStatus.ACTIVE, StageStatus.CHOICE.stepStatus())
        assertEquals(CfoStepStatus.ACTIVE, StageStatus.DEFER_TO_SIMULATOR.stepStatus())
        assertEquals(CfoStepStatus.WAITING, StageStatus.BLOCKED.stepStatus())
        assertEquals(CfoStepStatus.WAITING, StageStatus.SKIPPED.stepStatus())
        assertEquals(CfoStepStatus.WAITING, StageStatus.NOT_APPLICABLE.stepStatus())
    }
}
