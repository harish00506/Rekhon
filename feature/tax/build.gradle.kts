// :feature:tax — §38's regime comparison on screen (ADR-0084): old regime or new, slab by slab,
// with what the estimate leaves out shown as prominently as the figure (ADR-0072 §5).
plugins {
    alias(libs.plugins.cfo.android.feature)
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "com.aicfo.feature.tax"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

// Robolectric Compose tests run against the debug variant only, like every other feature module.
tasks.withType<Test>()
    .matching { it.name.contains("Release") }
    .configureEach { exclude("**/TaxScreenTest.class") }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":data:repository"))
    implementation(project(":domain:engines:tax"))

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
