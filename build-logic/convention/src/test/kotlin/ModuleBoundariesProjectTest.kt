import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests that [projectDependencyPaths] reads a module's project dependencies off a real Gradle project.
 *
 * Why:  the pure rules in [ModuleBoundaries] are only as good as the list they are handed. If the
 *       reader missed a configuration (api, compileOnly, test) or picked up an external library,
 *       the guard would pass while the rule was broken, or fail on a legitimate build.
 * What: builds a throwaway project tree with Gradle's ProjectBuilder and checks which paths come back.
 * Result: the wiring that feeds the guard is covered without a full Android build.
 * Changelog: 2026-11-22 — Created for the W06b fact-check.
 */
class ModuleBoundariesProjectTest {

    /** Project dependencies are found in every configuration, not only `implementation`. */
    @Test
    fun readsProjectDependenciesFromEveryConfiguration() {
        val root = ProjectBuilder.builder().withName("root").build()
        val feature = ProjectBuilder.builder().withName("goals").withParent(root).build()
        val a = ProjectBuilder.builder().withName("a").withParent(root).build()
        val b = ProjectBuilder.builder().withName("b").withParent(root).build()
        val c = ProjectBuilder.builder().withName("c").withParent(root).build()
        listOf(feature, a, b, c).forEach { it.pluginManager.apply("java-library") }
        feature.dependencies.add("implementation", feature.dependencies.project(mapOf("path" to a.path)))
        feature.dependencies.add("api", feature.dependencies.project(mapOf("path" to b.path)))
        feature.dependencies.add("testImplementation", feature.dependencies.project(mapOf("path" to c.path)))

        assertEquals(setOf(a.path, b.path, c.path), feature.projectDependencyPaths().toSet())
    }

    /** External libraries are not project dependencies and must be ignored. */
    @Test
    fun ignoresExternalDependencies() {
        val root = ProjectBuilder.builder().withName("root").build()
        val feature = ProjectBuilder.builder().withName("goals").withParent(root).build()
        feature.pluginManager.apply("java-library")
        feature.dependencies.add("implementation", "org.jetbrains.kotlin:kotlin-stdlib:2.1.20")

        assertEquals(emptyList<String>(), feature.projectDependencyPaths())
    }

    /** A module with no dependencies returns an empty list. */
    @Test
    fun moduleWithoutDependenciesReturnsEmptyList() {
        val root = ProjectBuilder.builder().withName("root").build()
        val feature = ProjectBuilder.builder().withName("goals").withParent(root).build()
        feature.pluginManager.apply("java-library")

        assertEquals(emptyList<String>(), feature.projectDependencyPaths())
    }
}
