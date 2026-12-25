package com.aicfo.feature.dashboard

import com.aicfo.domain.engines.orderofoperations.StageReason
import com.aicfo.domain.engines.orderofoperations.StageStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The words for a skipped step (issue 7.5; §36).
 * Why:  the tax step said "Can't check yet" beside a button that checks it.
 * Changelog: 2026-12-25 — Created.
 */
class OrderOfOperationsLabelsTest {
    @Test
    fun `the tax step names the comparison, other skipped steps say they cannot be checked`() {
        StageReason.entries.forEach { reason ->
            val expected =
                if (reason == StageReason.NO_REGIME_COMPARATOR) {
                    R.string.foo_status_compare_tax
                } else {
                    R.string.foo_status_skipped
                }
            assertEquals(reason.name, expected, OrderOfOperationsLabels.status(StageStatus.SKIPPED, reason))
        }
    }
}
