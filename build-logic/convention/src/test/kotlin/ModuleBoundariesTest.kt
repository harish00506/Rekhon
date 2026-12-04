import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the pure module-boundary decision logic ([ModuleBoundaries]).
 *
 * Why:  P-08 — which module may depend on which is a deterministic decision, so it is tested without
 *       a Gradle build. [ModuleBoundariesProjectTest] covers reading the dependencies off a real
 *       project; the end-to-end failure was proved by breaking the real tree on purpose.
 * What: the allowed graph passes, every forbidden edge fails with the rule's id and the offending
 *       path, ungoverned modules pass, and the module-name prefix is matched on a whole segment.
 * Result: a regression here means ARC-001 or ARC-005 stopped being enforced.
 * Changelog: 2026-11-22 — Created for the W06b fact-check (the layer rules held but nothing kept
 *            them true).
 */
class ModuleBoundariesTest {
    /** A feature may use the shared building blocks, the repository layer and engines. */
    @Test
    fun featureUsingAllowedModulesHasNoViolation() {
        val deps =
            listOf(
                ":core:common",
                ":core:model",
                ":core:designsystem",
                ":data:repository",
                ":domain:engines:budget",
            )
        assertNull(ModuleBoundaries.violationMessage(":feature:budgets", deps))
    }

    /** ARC-001: one feature depending on another is a violation naming both. */
    @Test
    fun featureDependingOnAnotherFeatureViolates() {
        val message = ModuleBoundaries.violationMessage(":feature:goals", listOf(":feature:budgets"))
        assertNotNull(message)
        assertTrue(message!!.contains("ARC-001"))
        assertTrue(message.contains(":feature:goals"))
        assertTrue(message.contains(":feature:budgets"))
    }

    /** ARC-005: a feature reaching the Room module directly is a violation. */
    @Test
    fun featureDependingOnCoreDatabaseViolates() {
        val message = ModuleBoundaries.violationMessage(":feature:goals", listOf(":core:database"))
        assertNotNull(message)
        assertTrue(message!!.contains("ARC-005"))
        assertTrue(message.contains(":core:database"))
    }

    /** One module breaking both rules reports both, so the author fixes them in one pass. */
    @Test
    fun featureBreakingBothRulesReportsBoth() {
        val message =
            ModuleBoundaries.violationMessage(
                ":feature:goals",
                listOf(":core:database", ":feature:budgets"),
            )
        assertNotNull(message)
        assertTrue(message!!.contains("ARC-001"))
        assertTrue(message.contains("ARC-005"))
    }

    /** The dependency flows one way: an engine must not depend on a feature. */
    @Test
    fun domainModuleDependingOnFeatureViolates() {
        val message = ModuleBoundaries.violationMessage(":domain:engines:budget", listOf(":feature:budgets"))
        assertNotNull(message)
        assertTrue(message!!.contains("ARC-001"))
    }

    /** ARC-005: an engine must not touch the Room module either. */
    @Test
    fun domainModuleDependingOnCoreDatabaseViolates() {
        val message = ModuleBoundaries.violationMessage(":domain:engines:budget", listOf(":core:database"))
        assertNotNull(message)
        assertTrue(message!!.contains("ARC-005"))
    }

    /** An engine using the pure core modules is the intended shape. */
    @Test
    fun domainModuleUsingCoreModelHasNoViolation() {
        val deps = listOf(":core:model", ":core:common", ":domain:engines:goals")
        assertNull(ModuleBoundaries.violationMessage(":domain:engines:budget", deps))
    }

    /** The app module and the data layer legitimately depend on the database module. */
    @Test
    fun ungovernedModulesMayDependOnCoreDatabase() {
        assertNull(ModuleBoundaries.violationMessage(":app", listOf(":core:database", ":feature:budgets")))
        assertNull(ModuleBoundaries.violationMessage(":data:repository", listOf(":core:database")))
        assertNull(ModuleBoundaries.violationMessage(":sync:backup", listOf(":core:database")))
    }

    /** No dependencies at all is never a violation. */
    @Test
    fun emptyDependencyListHasNoViolation() {
        assertNull(ModuleBoundaries.violationMessage(":feature:goals", emptyList()))
    }

    /** A module that merely starts with the word "feature" is not a feature module. */
    @Test
    fun prefixIsMatchedOnAWholeSegment() {
        assertNull(ModuleBoundaries.violationMessage(":featureflags", listOf(":feature:budgets")))
        assertNull(ModuleBoundaries.violationMessage(":feature:goals", listOf(":featureflags")))
        assertNull(ModuleBoundaries.violationMessage(":feature:goals", listOf(":core:databasekit")))
    }

    /** A child of the database module is still the database module. */
    @Test
    fun childOfCoreDatabaseCountsAsCoreDatabase() {
        val message = ModuleBoundaries.violationMessage(":feature:goals", listOf(":core:database:schemas"))
        assertNotNull(message)
        assertTrue(message!!.contains("ARC-005"))
    }

    /** P-08: the same input gives the same message however the dependencies were ordered. */
    @Test
    fun messageDoesNotDependOnDependencyOrder() {
        val forward = ModuleBoundaries.violationMessage(":feature:a", listOf(":feature:b", ":feature:c"))
        val backward = ModuleBoundaries.violationMessage(":feature:a", listOf(":feature:c", ":feature:b"))
        assertEquals(forward, backward)
    }

    /** The same dependency declared in two configurations is reported once. */
    @Test
    fun duplicateDependenciesAreReportedOnce() {
        val message = ModuleBoundaries.violationMessage(":feature:a", listOf(":feature:b", ":feature:b"))
        assertEquals(1, Regex(":feature:b").findAll(message!!).count())
    }
}
