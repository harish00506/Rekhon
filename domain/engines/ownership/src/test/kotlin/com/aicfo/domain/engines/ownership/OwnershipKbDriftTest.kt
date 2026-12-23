package com.aicfo.domain.engines.ownership

import com.aicfo.domain.engines.ownership.types.ItemKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Holds [OwnershipKnowledge] to `ai/knowledge/ownership-kb.json` (CLAUDE.md §6, ADR-0090).
 *
 * Why:  the engine reads a typed copy, and a copy is only safe while something proves it is one.
 * What: the version, every kind's life, and every threshold.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
class OwnershipKbDriftTest {
    private val kb = kbFile().readText()
    private val knowledge = OwnershipKnowledge.BUNDLED

    @Test
    fun `the version matches`() {
        val versions = Regex("\"version\"\\s*:\\s*\"([^\"]+)\"").findAll(kb).map { it.groupValues[1] }.toSet()
        assertEquals("every block and the file share one version", setOf(knowledge.version), versions)
    }

    @Test
    fun `every kind has a life, and it is the file's`() {
        val block = Regex("\"typical_months\"\\s*:\\s*\\{([^}]*)}").find(kb)!!.groupValues[1]
        val inFile =
            Regex("\"([A-Z_]+)\"\\s*:\\s*(\\d+)").findAll(block)
                .associate { it.groupValues[1] to it.groupValues[2].toInt() }
        assertEquals(inFile, knowledge.usualLifeMonths.mapKeys { it.key.name })
        assertEquals(ItemKind.entries.toSet(), knowledge.usualLifeMonths.keys)
    }

    @Test
    fun `every threshold matches`() {
        assertEquals(number("plan_ahead_months"), knowledge.planAheadMonths)
        assertEquals(number("max_repair_bps"), knowledge.maxRepairBps)
        assertEquals(number("late_max_repair_bps"), knowledge.lateMaxRepairBps)
        assertEquals(number("recent_repair_months"), knowledge.recentRepairMonths)
        assertEquals(number("due_soon_days"), knowledge.renewalDueSoonDays)
    }

    private fun number(key: String): Int = Regex("\"$key\"\\s*:\\s*(\\d+)").find(kb)!!.groupValues[1].toInt()

    private fun kbFile(): File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "ai/knowledge/ownership-kb.json") }
            .first { it.isFile }
}
