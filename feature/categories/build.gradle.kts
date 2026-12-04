// :feature:categories — FR-SET-001's category taxonomy editor (issue 4.1). Feature module
// (ARC-001): it never depends on another feature, and cross-feature navigation goes through :app's
// typed nav graph.
//
// It lives in its own module rather than inside :feature:transactions because FR-SET-001 files the
// categories editor under Settings, not under Money. No settings shell exists yet — 11.3 (consents)
// and 11.4 (erase-all) are separate issues and there is no issue for the shell itself — so this is
// the first of those screens to be built, and a module is what lets the rest join it later without
// unpicking a feature-to-feature dependency ARC-001 forbids.
plugins {
    alias(libs.plugins.cfo.android.feature)
    // ADR-0082: deliberately not in the feature convention plugin (ADR-0066 §2) — this module's
    // screens get the light/dark/200% renders §21.5 asks for, so it pays the renderer's cost.
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "com.aicfo.feature.categories"

    testOptions {
        // Robolectric renders this module's own strings.xml and theme; without the real resources
        // every stringResource() would come back blank and the flow test would assert nothing.
        unitTests.isIncludeAndroidResources = true
    }
}

// The Compose UI test launches a ComponentActivity, which only exists in the merged manifest of the
// debug variant — `androidx.compose.ui:ui-test-manifest` is a `debugImplementation` dependency by
// design. So it runs on debug only, exactly as :feature:accounts does. The release variant still
// runs every other test in this module.
tasks.withType<Test>()
    .matching { it.name.contains("Release") }
    .configureEach { exclude("**/CategoriesFlowTest.class") }

dependencies {
    // Category and CategoryNature — the domain types the ViewModel exposes (ARC-005).
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    // ARC-001's chain is feature -> domain -> data/core, so the repository sits below this module.
    implementation(project(":data:repository"))

    // Compose UI tests run on the JVM here (the :feature:accounts pattern): the flow is checked on
    // every `test` run, not only when an emulator happens to be up.
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    // Turbine and kotlinx-coroutines-test arrive from the feature convention plugin.
}
