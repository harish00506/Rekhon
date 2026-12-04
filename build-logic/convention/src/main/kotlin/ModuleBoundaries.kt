/**
 * ARC-001 / ARC-005 decision logic — kept pure so it is deterministic and unit-testable (P-08).
 *
 * Why:  CLAUDE.md §2 says "feature modules never depend on each other" (ARC-001) and "repositories
 *       are the only classes that touch DAOs" (ARC-005). Both were true of the tree and both were
 *       checked by nothing: adding `implementation(project(":feature:other"))` or
 *       `implementation(project(":core:database"))` to a feature compiled and passed CI. A rule that
 *       holds only because nobody has broken it yet is a habit, not a guard (found while
 *       fact-checking W06b, 2026-11-22). Separating the decision from the Gradle wiring, as
 *       [Arc002] does, lets it be tested without a build.
 * What: for a `:feature:*` or `:domain:*` module, decides whether its project dependencies include
 *       another feature (ARC-001) or the Room module `:core:database` (ARC-005).
 * Result: [enforceModuleBoundaries] wires this into afterEvaluate; tests assert it here.
 * Changelog: 2026-11-22 — Created. `:app`, `:data:*` and `:sync:*` are deliberately ungoverned: the
 *            app wires Hilt across everything, and the data layer is what ARC-005 says may touch
 *            the database. `:domain:*` was added to ARC-001 because the graph is one-way
 *            (feature → domain), so an engine depending on a feature reverses it.
 */
internal object ModuleBoundaries {
    private const val FEATURE_PREFIX = ":feature:"
    private const val DOMAIN_PREFIX = ":domain:"
    private const val DATABASE_MODULE = ":core:database"

    /**
     * Decides whether a module's project dependencies break ARC-001 or ARC-005.
     * Why:    one place states which edges of the module graph are forbidden.
     * What:   returns null for an ungoverned module or a clean one; otherwise one line per broken
     *         rule, listing the offending paths sorted so the message never depends on the order
     *         Gradle happened to declare them (P-08).
     * Result: the message the build fails with, or null.
     * Input:  [modulePath] — the module's Gradle path, e.g. ":feature:goals";
     *         [dependencyPaths] — the Gradle paths of its project dependencies, any order, any
     *         duplicates.
     * Output: the violation text, or null when the module is allowed to depend on all of them.
     */
    fun violationMessage(modulePath: String, dependencyPaths: Collection<String>): String? {
        if (!isGoverned(modulePath)) return null
        val dependencies = dependencyPaths.toSortedSet()
        val otherFeatures = dependencies.filter { it.startsWith(FEATURE_PREFIX) && it != modulePath }
        val databases = dependencies.filter(::isDatabaseModule)
        val lines =
            listOfNotNull(
                otherFeatures.takeIf { it.isNotEmpty() }?.let { featureMessage(modulePath, it) },
                databases.takeIf { it.isNotEmpty() }?.let { databaseMessage(modulePath, it) },
            )
        return lines.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    /** True for the modules these rules govern: every `:feature:*` and `:domain:*` module. */
    private fun isGoverned(modulePath: String): Boolean =
        modulePath.startsWith(FEATURE_PREFIX) || modulePath.startsWith(DOMAIN_PREFIX)

    /** True for `:core:database` and anything beneath it, but not a module that merely shares the prefix. */
    private fun isDatabaseModule(path: String): Boolean =
        path == DATABASE_MODULE || path.startsWith("$DATABASE_MODULE:")

    /** The ARC-001 message: names the module, the features it reached for, and the way out. */
    private fun featureMessage(modulePath: String, features: List<String>): String =
        "ARC-001 violation: '$modulePath' depends on ${features.joinToString()}. Feature modules never " +
            "depend on each other, and :domain:* never depends on a feature; cross-feature navigation " +
            "goes through the nav graph with typed routes (SRS §21.2)."

    /** The ARC-005 message: names the module, the database module it reached for, and the way out. */
    private fun databaseMessage(modulePath: String, databases: List<String>): String =
        "ARC-005 violation: '$modulePath' depends on ${databases.joinToString()}. Only :data:repository " +
            "may touch DAOs; screens and engines see domain models, never Room types (SRS §21.2)."
}
