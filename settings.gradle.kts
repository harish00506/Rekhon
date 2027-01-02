// =============================================================================
// settings.gradle.kts — declares the §21.2 module graph and repositories.
//
// Why:  Issue 1.1 / ARC-001 require the one-way module graph (feature → domain →
//       data/core) to be real and buildable; this file is where every module is
//       registered and where the build-logic convention plugins are included.
// What: pluginManagement (includes ./build-logic), dependencyResolutionManagement
//       (single repo set + the version catalog), and the full include(...) list.
// Result: `./gradlew projects` lists the complete §21.2 graph.
// Changelog:
//   2026-07-19 — Created for issue 1.1 (Gradle multi-module skeleton).
// =============================================================================

@file:Suppress("UnstableApiUsage")

pluginManagement {
    // Convention plugins live in an isolated composite build so the module scripts
    // stay tiny and consistent (see build-logic/).
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Modules must not declare their own repositories; fail the build if they try.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "ai-personal-cfo"

// --- §21.2 module graph -------------------------------------------------------
// :app                     single-activity Compose host, nav graph, Hilt graph
include(":app")

// :core:*                  portable primitives + Android infra
include(":core:model")          // pure Kotlin/JVM — Money, Result, provenance
include(":core:common")         // pure Kotlin/JVM — Clock, DispatcherProvider
include(":core:database")       // Room + SQLCipher, DAOs, migrations
include(":core:datastore")      // Proto DataStore — settings + consent ledger
include(":core:network")        // Retrofit/OkHttp edge (offline-first)
include(":core:crypto")         // Tink / Keystore key management
include(":core:designsystem")   // M3 theme tokens + Compose components

// :domain:*                pure-Kotlin engines + use cases (ARC-002/003)
include(":domain:engines:forecast") // §9 AI-FCT — 90-day liquid-balance forecast, P10/P50/P90, crunch days
include(":domain:engines:quicksetup") // FR-ONB-002 seeds -> budget envelopes + emergency target
include(":domain:engines:networth")    // FR-ACC-005 assets - liabilities + the daily snapshot
include(":domain:engines:recurring")   // FR-TXN-006 proposes recurring series from the ledger
include(":domain:engines:receipt")     // FR-OCR-003 reads total/date/merchant/GST off recognised text
include(":domain:engines:sms")         // §18/§23 reads amount/direction/payee off an opt-in bank alert
include(":domain:engines:classification") // §8.1 Stage 1 — merchant → category, with confidence + evidence
include(":domain:engines:nature")      // §8.3 — what a rupee became: Need/Want/Invest/Asset/Liability
include(":domain:engines:budget")      // §5.5 — FR-BUD-002/003 suggested budgets + spent/pace/projection
include(":domain:engines:safetospend") // §5.2/§14 AI-STS — what is left to spend this month, and why
include(":domain:engines:card")        // §5.7 FR-ACC-002 — a card's billing cycle, utilisation and reminders
include(":domain:engines:loan")        // §5.8 FR-ACC-003 — a loan's EMI and its principal/interest split
include(":domain:engines:investment") // §11 AI-INV — a holding's value, gain and money-weighted return
include(":domain:engines:goals")      // §15 AI-GOAL — target + date -> required monthly, ETA, horizon
include(":domain:engines:emergencyfund") // §10.1 AI-EMF — essentials × multiplier M -> target, runway, coach
include(":domain:engines:orderofoperations") // §36 AI-FOO — the surplus down the eight-stage waterfall
include(":domain:engines:stream")      // §8.2 AI-CLS Stage 2 — each expense stream FIXED / SEMI_FIXED / VARIABLE
include(":domain:engines:seasonality") // §9.3 AI-SEAS — seasonal index per category/month + the forecast's monthly factor
include(":domain:engines:healthscore") // §14 AI-FHS — five weighted pillars -> a 0–1000 score, band, contributions, lever
include(":domain:engines:insight")     // §7.2 AI-ORCH — engine results -> a deduplicated, ranked insight feed
include(":domain:engines:notification") // §17.2 AI-NTF — what may interrupt the user, and when
include(":domain:engines:guardrail") // AI-ARC-004 AI-GRD — no unverified figure reaches the user
include(":domain:engines:purchase") // §13 AI-PA — can I afford this? the verdict and its trace
include(":domain:engines:simulator") // §36/§40.2 AI-SIM — prepay vs invest, and which debt first
include(":domain:engines:calculator") // ADR-0099 AI-CALC — the six calculators the assistant can open
include(":domain:engines:vehicle")   // §12 AI-VEH — when the next service falls due, and what it will cost
include(":domain:engines:appliance") // §12 AI-APP — an appliance's next service, its consumables, its warranty and what it costs to run
include(":domain:engines:ownership") // ADR-0090 AI-OWN — owned things, repair or replace, and yearly renewals
include(":domain:engines:insurance") // §39.1 AI-INS — term and health cover gaps, and the endowment detector
include(":domain:engines:tax") // §38 AI-TAX — the two regimes, capital gains, and what it will not estimate

// :spike:* — time-boxed feasibility work. Never shipped; see the module build file.
include(":spike:kmp") // issue 13.7 — can the money math run on Kotlin/Native?
include(":domain:engines:chat")      // §19 AI-CHAT — intent -> registry tools -> a guardrailed reply
include(":domain:engines:marketsignal") // §30 AI-MKT — cached closes -> an opportunity score and its measured hit rate
include(":domain:usecase")

// :data:*                  the ONLY DAO/network touchers (ARC-005)
include(":data:repository")
include(":data:sms")            // the phone's inbox, behind READ_SMS + an explicit consent (3.9)

// :ml:*                    on-device ML behind interfaces
include(":ml:ocr")              // ML Kit Text Recognition v2
include(":ml:llm")              // on-device LLM behind LlmEngine

// :feature:*               Compose screens + ViewModels (never depend on each other)
include(":feature:advisor")     // §13 AI-PA — can I afford this, and the trace that says why
include(":feature:accounts")    // FR-ACC-001/007 — CRUD for all eleven account types
include(":feature:budgets")     // FR-BUD-001/002/003 — per-category budgets and suggestions (4.4)
include(":feature:categories")  // FR-SET-001 — the category taxonomy editor (issue 4.1)
include(":feature:dashboard")
include(":feature:goals")        // §15 AI-GOAL — targets, their required monthly, and the horizon
include(":feature:emergencyfund") // §10.1 AI-EMF — the runway, the target, and the evidence behind both
include(":feature:settings")     // FR-SET-001 — income, consents and the app lock, after onboarding
include(":feature:onboarding")
include(":feature:transactions")
include(":feature:owned")        // ADR-0090 — things owned, repair or replace, yearly renewals
include(":feature:vehicle")      // §12 AI-VEH — the vehicles, when each is due and what it will cost
include(":feature:chat")         // §19 AI-CHAT — ask about your own money, in words
include(":feature:market")       // §30 AI-MKT — is today a better day than usual to deploy?
include(":feature:tax")          // §38 AI-TAX — old regime or new, with the working and what it left out (ADR-0084)

// :sync:*                  E2EE backup/restore
include(":sync:backup")

// :widget                  Glance home-screen widget
include(":widget")

// :lint                    custom Android Lint detectors that make MNY-001 / TIM-001 / ARC-006 and
//                          the strings + PII-logging bans fail the build (issue 1.5). Build tooling,
//                          not a product module — it ships in no APK. Outside the §21.2 graph, so
//                          see docs/adr/0001-custom-lint-module-and-money-heuristic.md.
include(":lint")
