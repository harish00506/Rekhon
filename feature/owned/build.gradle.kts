// :feature:owned — the things a household owns, their repairs, and its yearly renewals (ADR-0090).
// Feature module (ARC-001): it never depends on another feature; the way to the buy list goes
// through :app's nav graph.
plugins {
    alias(libs.plugins.cfo.android.feature)
    // ADR-0082: this module's screen gets the light/dark/200% renders §21.5 asks for.
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "com.aicfo.feature.owned"

    testOptions {
        // Robolectric renders this module's own strings.xml and theme.
        unitTests.isIncludeAndroidResources = true
    }
}

// The Compose UI test launches a ComponentActivity, which only the debug manifest has.
tasks.withType<Test>()
    .matching { it.name.contains("Release") }
    .configureEach { exclude("**/OwnedScreenTest.class") }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":data:repository"))
    // The stages and the advice this screen words; :app builds the engine itself.
    implementation(project(":domain:engines:ownership"))
    // The buy list's own types, which its fake in this module's tests must name.
    testImplementation(project(":domain:engines:purchase"))

    testImplementation(testFixtures(project(":core:common")))
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
