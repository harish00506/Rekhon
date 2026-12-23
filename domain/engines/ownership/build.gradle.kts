// :domain:engines:ownership — the things a household owns and the yearly renewals it pays for
// (ADR-0090). Pure Kotlin (ARC-002): it is handed items, their repairs, the renewals and today's
// date, and answers when each one needs a decision. It reads no database and no clock.
plugins {
    alias(libs.plugins.cfo.kotlin.library)
}

dependencies {
    // api, not implementation: Money and EngineProvenance appear on this engine's public surface,
    // so every caller must be able to name them.
    api(project(":core:model"))
    api(project(":core:common"))

    // Issue 12.1's shared golden-file + seeded-determinism harness. Test-only, so ARC-002 holds.
    testImplementation(testFixtures(project(":core:common")))
}
