// :domain:engines:calculator — AI-CALC, ADR-0099. The six calculators the assistant can open: bond,
// deposit, monthly investment, loan EMI, savings goal and inflation.
//
// Pure Kotlin/JVM (ARC-002). It depends on :domain:engines:loan because the accounts screen already has
// an EMI, and two definitions of one instalment would disagree by a paisa sooner or later.
plugins {
    alias(libs.plugins.cfo.kotlin.library)
}

dependencies {
    api(project(":core:model"))
    api(project(":core:common"))
    implementation(project(":domain:engines:loan"))
}
