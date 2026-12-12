---
name: sonar-analysis
description: Run the binding pre-commit SonarQube analysis for AI Personal CFO (CLAUDE.md §8.1, ADR-0081) and bring it to zero open issues. Use before every git commit, when the user says "run sonar", "sonarqube", "static analysis", or when a Sonar result looks suspiciously clean.
---

# Run SonarQube before every commit (ADR-0081)

**Binding.** Before `git commit`, run the analysis and bring it to **zero open issues**:

```bash
SONAR_TOKEN=… SONAR_HOST_URL=… ./gradlew sonarAnalysis
```

- **`sonarAnalysis`, never bare `sonar`.** The bare task publishes from whatever is on disk:
  a stale `lint-results-debug.xml` re-reports findings you already fixed, and coverage reads 0%.
  `sonarAnalysis` re-runs every module's `lintDebug` and `koverXmlReport` first.
- **Fix what it finds.** A finding is either a real defect (fix the code) or a rule that is wrong
  for this file (switch it off in `build.gradle.kts`'s `sonar.issue.ignore.multicriteria` **with
  the argument written beside the path** — never as a "won't fix" click in the server's database,
  which no reviewer reads and a volume wipe erases). The bar for a new exclusion is the table in
  [ADR-0081](../../../docs/adr/0081-static-analysis-gets-a-server-and-the-first-run-was-vacuous.md) §3.
- **Re-run until it is clean**, then commit. Code changed after the last analysis is code the
  analysis never saw — including a test you rewrote to satisfy detekt.
- **Check the denominator before believing a clean result.** The honest size of this repo is
  **≈582 files / ≈51,400 ncloc**. An analysis reporting ~293 files or ~17,700 ncloc has silently
  dropped every Android module and means nothing — this has already happened once (ADR-0081 §2,
  `FLOW.md` §2.32).
- **It is a pre-commit gate, not a build gate.** `sonar.skipProject` is true when `SONAR_TOKEN` is
  unset, so ktlint, detekt, `lintDebug` and `:lint` remain the gates that work offline (P-04).
  Local setup — container, port, credentials — is in ADR-0081.
- **Agent-followed, not build-enforced** — the same honesty CLAUDE.md §10 applies to session
  records. Nothing in Gradle or CI fails because somebody skipped it. If you want it enforced, add
  a pre-commit hook or a CI job with a server, and record that decision.
