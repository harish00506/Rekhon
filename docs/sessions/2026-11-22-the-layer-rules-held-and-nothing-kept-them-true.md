# 2026-11-22 — the layer rules held, and nothing kept them true

Started as a LinkedIn explainer (a functional-flow page, a 3D map, the W06b post, its poster and animation).
Fact-checking W06b's claim that the layers only talk to their neighbours found that ARC-001 and ARC-005 were
true of the tree and checked by nothing: `Arc002` was the only guard. The user asked for the Gradle check.

## Decisions this session

- **A guard for ARC-001 and ARC-005, shaped like `Arc002`.** A pure decision object (`ModuleBoundaries`), a
  small Gradle reader (`projectDependencyPaths`, `enforceModuleBoundaries`), and one call in each of the two
  convention plugins. It fails the build at configuration time with the rule's id, the module and the
  offending dependency. Chosen over a Gradle TestKit functional test of the whole plugin, because the existing
  one only works by failing before the plugin needs the version catalog and AGP; proving the wiring against the
  real tree (below) is cheaper and stronger.
- **What it forbids.** A `:feature:*` module must not depend on another feature or on `:core:database`. A
  `:domain:*` module must not depend on a feature or on `:core:database`. **Deliberately ungoverned:** `:app`
  (wires Hilt across everything), `:data:*` (what ARC-005 says may touch the database) and `:sync:*`
  (`:sync:backup` depends on `:core:database`). So the guard does **not** make "only the repository touches
  storage" true, and the poster's Storage and Go-between cards still say "Not yet proven".
- **`:domain:*` → `:data:*` is not forbidden.** `CLAUDE.md` says `feature → domain → data/core`, which can be
  read either way, and the grep found no such edge, so enforcing it would be inventing a rule.
- **Found, not fixed:** `FinancialSetupCoordinator` (onboarding) and `MoneyPlanWriter` (settings) inject
  `QuickSetupEngine` directly, so "screens only talk to the go-between" is a design intent with two exceptions.
  The post says "meant to talk only to". No dependency edge is involved (features may depend on engine
  modules), so the guard cannot see it.
- **Not done, and needs a decision:** an ADR and a `DECISIONS.md` row for the guard. `DECISIONS.md` has
  uncommitted edits from before this session and the next ADR number is 0083, so it is left for the owner.

## Flow changed this session

None at runtime. Build-time only:

    ./gradlew <any task>
      → configure :feature:* / :domain:* module
        → CfoAndroidFeatureConventionPlugin.apply / CfoKotlinLibraryConventionPlugin.apply
          → enforceModuleBoundaries()                         registers an afterEvaluate hook
            → (module script declares its dependencies)
              → projectDependencyPaths()                      every configuration, project deps only
                → ModuleBoundaries.violationMessage()         pure: ARC-001 / ARC-005
                  → GradleException("ARC-00x violation: …")   build fails before any task runs

## Code changed this session

| Path | What it does now |
|------|------------------|
| `build-logic/convention/src/main/kotlin/ModuleBoundaries.kt` | New. Pure rules: a feature or engine may not depend on another feature (ARC-001) or on `:core:database` (ARC-005). |
| `build-logic/convention/src/main/kotlin/ModuleBoundariesGuard.kt` | New. Reads a module's project dependencies; throws if the rules are broken. |
| `build-logic/convention/src/main/kotlin/CfoAndroidFeatureConventionPlugin.kt` | Calls `enforceModuleBoundaries()`. |
| `build-logic/convention/src/main/kotlin/CfoKotlinLibraryConventionPlugin.kt` | Calls `enforceModuleBoundaries()`. |
| `build-logic/convention/src/test/kotlin/ModuleBoundariesTest.kt` | New. 13 tests: allowed graph, each forbidden edge, ungoverned modules, whole-segment prefixes, order and duplicates. |
| `build-logic/convention/src/test/kotlin/ModuleBoundariesProjectTest.kt` | New. 3 `ProjectBuilder` tests: every configuration is read, external libraries ignored, empty module. |
| `docs/linkedin-posts.md` | W06b: copy, asset notes, fact-check. |
| `docs/design/posters/build_w06b_*.py`, `record_w06b_animation.sh` | W06b poster and animation builders. |
| `docs/functional-flow.html`, `docs/functional-flow-3d.html` | A 2D explainer and a 3D map of `FLOW.md`. |

## Proof

- Baseline before changes: `./gradlew -p build-logic :convention:test` → 5 tests, 0 failures (JDK 21).
- After: 21 tests (5 + 16 new), 0 failures, run with `--rerun-tasks`.
- Clean tree: `./gradlew help` → BUILD SUCCESSFUL, so no existing module breaks the new rules.
- Broken on purpose, each one failing with the right id, then restored byte-for-byte (SHA-256 checked):
  `:feature:goals` → `:feature:budgets` (ARC-001) · `:feature:goals` → `:core:database` (ARC-005) ·
  `:domain:engines:budget` → `:feature:goals` (ARC-001) · `:domain:engines:budget` → `:core:database` (ARC-005).
- **Not run:** SonarQube (`CLAUDE.md` §8.1) — nothing was committed, so the gate has not fired; run
  `./gradlew sonarAnalysis` before committing. Also not run: ktlint/detekt on `build-logic`, and
  `./gradlew unitTests` for the app modules (only the build-logic tests were run).
