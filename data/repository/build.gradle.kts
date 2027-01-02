// :data:repository — the ONLY modules that touch DAOs or network (ARC-005). Exposes
// domain models to ViewModels; depends downward on core + domain.
plugins {
    alias(libs.plugins.cfo.android.library)
    // Issue 5.4: §5.10's export archive is JSON. kotlinx.serialization was already the project's
    // one serializer (DECISIONS.md); this module is a new consumer of it, not a new dependency.
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.aicfo.data.repository"

    // Issue 8.3: the restore drill's fixture and parity reader are shared by the JVM drill and the
    // instrumented one, so both seed the same rows and compare them the same way.
    sourceSets {
        getByName("test").kotlin.srcDir("src/sharedTest/kotlin")
        getByName("androidTest").kotlin.srcDir("src/sharedTest/kotlin")
    }

    defaultConfig {
        // Issue 8.2: the backup → wipe → restore round trip on real SQLCipher. Without the AndroidX
        // runner a library's instrumentation falls back to the legacy runner and crashes with 0 tests.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    testOptions {
        // Robolectric needs the merged Android resources to boot its runtime.
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    // api, not implementation: AuditEvent/AuditMethod appear on AuditLogRepository's public
    // surface, so callers (the DI graph, the lock ViewModel) must be able to name them.
    api(project(":core:model"))
    api(project(":core:common"))
    implementation(project(":core:database"))
    // Issue 2.4: demo mode's on/off flag is a setting, and settings live in Proto DataStore
    // (§21.3, SharedPreferences banned). data → core is the allowed direction (ARC-001).
    implementation(project(":core:datastore"))
    implementation(project(":domain:usecase"))

    // api: QuickSetupPlan and BudgetEnvelope appear on QuickSetupRepository's public surface, so
    // the ViewModels that call it must be able to name them (issue 2.3).
    api(project(":domain:engines:quicksetup"))
    // Issue 3.8: the receipt pipeline. `api` on all three, because ReceiptFields, RecognizedText
    // and StoredImage all appear on ReceiptRepository's public surface — the ViewModel pre-fills
    // from the first and the DI graph names the others (FR-OCR-002/003/005).
    api(project(":domain:engines:receipt"))
    api(project(":ml:ocr"))
    api(project(":core:crypto"))

    // Issue 3.9: the SMS pipeline. `api` on both, for the reason the receipt line above gives —
    // SmsDraftFields' types and SmsInboxReader appear on SmsRepository's public surface, so the
    // ViewModel and the DI graph must be able to name them (§18, §23, P-01).
    api(project(":domain:engines:sms"))
    api(project(":data:sms"))

    // Issue 2.6: the net-worth engine FR-ACC-005 requires; the repository hands it balances
    // and stores what it returns, computing nothing of its own (P-03).
    api(project(":domain:engines:networth"))
    // Issue 3.7: FR-TXN-006's detector. `api` — RecurringSeries is what observeSuggestions emits,
    // so the transactions ViewModel must be able to name it (the reasoning `:networth` set above).
    api(project(":domain:engines:recurring"))
    // Issue 4.2: SRS §8.1 Stage 1. `api` — CategorySuggestion is what suggestCategory returns, so
    // the add-transaction ViewModel must be able to name it (the reasoning `:networth` set above).
    api(project(":domain:engines:classification"))
    // Issue 4.3: SRS §8.3. `api` — NatureVerdict and NatureBreakdown are what natureOf and
    // observeNatureBreakdown return, so the detail sheet and the dashboard must be able to name them.
    api(project(":domain:engines:nature"))
    // Issue 4.4: SRS §5.5. `api` — BudgetStatus and BudgetSuggestion are what CategoryBudget and
    // CategoryBudgetSuggestion expose, so the budgets ViewModel must be able to name them.
    api(project(":domain:engines:budget"))
    // Issue 5.2: SRS §5.2/§14. `api` — SafeToSpend is what observeSafeToSpend emits, breakdown and
    // all, so the dashboard must be able to name it and every line on it (the reasoning `:networth`
    // set above).
    api(project(":domain:engines:safetospend"))
    // Issue 6.1: SRS §5.7, FR-ACC-002. `api` — CardStatus and CardAlert are what this module emits,
    // both figures and the cycle dates included, so the accounts screen and the alert worker must be
    // able to name them (the reasoning `:networth` set above).
    api(project(":domain:engines:card"))
    // Issue 6.2: SRS §5.8, FR-ACC-003. `api` — AmortisationRow and AmortisationSchedule are what
    // this module emits, so the accounts screen must be able to name them (same reasoning as above).
    api(project(":domain:engines:loan"))
    // Issue 6.3: SRS §11, AI-INV. `api` — HoldingPerformance is what this module emits for every
    // investment account, so the accounts screen must be able to name it (same reasoning as above).
    api(project(":domain:engines:investment"))

    // Issue 7.1: GoalProjection is on GoalRepository's public surface, so `api` for the same reason
    // every other engine here is — a ViewModel has to be able to name what it renders.
    api(project(":domain:engines:goals"))
    api(project(":domain:engines:emergencyfund"))
    // Issue 7.5: OrderOfOperations is what OrderOfOperationsRepository emits, and the dashboard
    // renders its stages — `api` for the same reason as the two above.
    api(project(":domain:engines:orderofoperations"))
    // Issue 9.1: AI-CLS Stage 2. `api` — StreamProfile is what StreamRepository emits, so the
    // dashboard must be able to name it (the reasoning every engine above gives).
    api(project(":domain:engines:stream"))
    // Issue 9.2: AI-FCT. `api` — CashFlowForecast is what ForecastRepository emits.
    api(project(":domain:engines:forecast"))
    // Issue 9.4: AI-FHS. `api` — HealthScore is what HealthScoreRepository emits.
    api(project(":domain:engines:healthscore"))
    // Issue 9.5: AI-ORCH. `api` — Insight is what InsightRepository emits.
    api(project(":domain:engines:insight"))
    // Issue 9.6: AI-NTF. `api` — NotificationPlan is what NotificationRepository returns.
    api(project(":domain:engines:notification"))
    api(project(":domain:engines:purchase"))
    api(project(":domain:engines:simulator"))
    // ADR-0099: AI-CALC. `api` — a calculator card holds its terms and its answer.
    api(project(":domain:engines:calculator"))
    // ADR-0084: AI-TAX. `api` — TaxEstimate is what TaxRepository returns.
    api(project(":domain:engines:tax"))
    api(project(":domain:engines:vehicle"))
    // ADR-0090: AI-OWN and AI-APP. `api` — their types are what OwnershipRepository returns, and
    // :app builds both engines.
    api(project(":domain:engines:ownership"))
    api(project(":domain:engines:appliance"))
    api(project(":domain:engines:chat"))
    api(project(":domain:engines:marketsignal"))

    // withTransaction — the atomicity guarantee applySeeds is built on (issue 2.3).
    // api, not implementation: MarketDataApi is a parameter of RepositoryFactory.marketPrice, so
    // :app has to be able to name it to bind one (issue 6.5).
    api(project(":core:network"))

    implementation(libs.room.ktx)

    // Issue 3.6: FR-TXN-007's "infinite scroll via paging". `api`, not `implementation` — a
    // repository read returns Flow<PagingData<Transaction>>, so it is on the public surface and the
    // ViewModels that collect it must be able to name the type. PagingData is a container over a
    // :core:model type, not a Room type, so ARC-005 is untouched: no DAO or entity escapes here.
    api(libs.androidx.paging.runtime)
    // Lets TransactionDao's @Query return a PagingSource that Room invalidates on every write.
    implementation(libs.room.paging)
    testImplementation(libs.androidx.paging.testing)

    // Issue 2.2: the repository's SQL and mapping are tested against a real SQLite engine on the
    // JVM. Unencrypted and in-memory on purpose — SQLCipher needs a device, and what is under test
    // here is the query, not the encryption (see the test's class doc).
    testImplementation(libs.robolectric)
    // Brings androidx.test:core transitively, which is where ApplicationProvider lives.
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    // FakeClock / TestDispatchers (issue 1.3).
    testImplementation(testFixtures(project(":core:common")))

    // Issue 8.2: `BackupRestoreDeviceTest`. It runs in this module's own test package, so it opens
    // an encrypted database of its own and never touches the installed app's. The database and
    // datastore modules are named explicitly because the test builds the real stack by hand.
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(project(":core:database"))
    androidTestImplementation(project(":core:datastore"))
    androidTestImplementation(testFixtures(project(":core:common")))
}

// ProfileWipeCallSitesTest reads `DemoDao` from :core:database to check that both profile wipes
// call every delete it declares. A file read at runtime that Gradle does not know about leaves the
// task UP-TO-DATE on exactly the edit the test watches — issues 7.2, 11.5, 11.7, 13.1 and 13.5 each
// found that bug in a different guise, and 13.1's `configureOwnSourceAsTestInput()` does not cover
// it: that declares a module's OWN src/main, and this file lives in another module.
tasks.withType<Test>().configureEach {
    inputs.file(
        rootProject.file("core/database/src/main/kotlin/com/aicfo/core/database/dao/Daos.kt"),
    ).withPropertyName("databaseDaos")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
