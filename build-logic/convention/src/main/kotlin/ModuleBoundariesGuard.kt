import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

/**
 * Reads a module's project dependencies and fails the build if they break ARC-001 or ARC-005.
 *
 * Why:  the decision lives in [ModuleBoundaries]; this is the Gradle side that feeds it, split out so
 *       each half can be tested on its own (the same shape as [Arc002] and `enforceNoAndroidPlugins`).
 * What: [projectDependencyPaths] lists every project dependency across all configurations;
 *       [enforceModuleBoundaries] runs the decision after the module's own script has declared them.
 * Result: adding `project(":feature:other")` or `project(":core:database")` to a feature, or either to
 *         an engine, breaks the build at configuration time with the rule's id.
 * Changelog: 2026-11-22 — Created for the W06b fact-check.
 */

/**
 * Lists the Gradle paths of every project this module depends on.
 * Why:    the rules concern the module graph, so they need the edges, not the libraries.
 * What:   walks every configuration (implementation, api, compileOnly and the test ones), keeps only
 *         project dependencies and drops duplicates. Nothing is resolved, so it is cheap and safe to
 *         call during configuration.
 * Result: the module's outgoing edges in the project graph.
 * Input:  the receiver [Project]. Output: Gradle paths such as ":core:model", in first-seen order.
 */
internal fun Project.projectDependencyPaths(): List<String> =
    configurations
        .flatMap { it.dependencies.withType(ProjectDependency::class.java) }
        .map { it.path }
        .distinct()

/**
 * ARC-001 / ARC-005 guard: fail the build if a feature or engine module depends on what it must not.
 * Why:    §21.2 — makes "feature modules never depend on each other" and "only repositories touch
 *         DAOs" enforced rather than true by habit.
 * What:   after evaluation, collects the module's project dependencies and throws with a clear
 *         message if [ModuleBoundaries] finds a forbidden one.
 * Result: the build fails with an ARC-001 or ARC-005 message naming the module and the dependency.
 * Input:  the receiver [Project]. Output: none (may throw [GradleException]).
 */
internal fun Project.enforceModuleBoundaries() {
    afterEvaluate {
        val message = ModuleBoundaries.violationMessage(path, projectDependencyPaths()) ?: return@afterEvaluate
        throw GradleException(message)
    }
}
