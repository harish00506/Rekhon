package com.aicfo.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The outcomes of checking a cloud key (ADR-0089).
 *
 * Why:  a new outcome needs a sentence on the key card in four languages and a decision about
 *       whether the key is stored; this fails until someone has made both.
 * Changelog: 2026-12-22 — Created for ADR-0089.
 */
class CloudKeyCheckTest {
    @Test
    fun `the outcomes are the closed set the key card has words for`() {
        assertEquals(
            listOf("ACCEPTED", "REJECTED", "NO_CREDIT", "UNREACHABLE"),
            CloudKeyCheck.entries.map { it.name },
        )
    }
}
