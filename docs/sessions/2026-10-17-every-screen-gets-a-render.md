<!--
  Why:  CLAUDE.md §10 — one file per working session that changes code.
  What: the every-screen render pass (ADR-0082) — 21 new screenshot tests, 89 new baselines, the
        screens document built on them, and the application module's JVM collision.
  Result: a reader can see why coverage went from the critical flows to every screen, what the
          renders are for beyond the diff, and what the lock screen's picture cost.
  Changelog: 2026-10-17 — Created.
-->

# 2026-10-17 — Every screen, in a picture that cannot go stale (ADR-0082)

**Branch:** `dev` (`7dfeda3`)
**Versions:** VERSION **0.13.10 unchanged** · versionCode **74 unchanged** · schema **unchanged** —
no runtime code changed; this is tests, baselines and documents, like the SonarQube chore before it.

**Asked for:** a document of all the screens, with screenshots.

---

## 1 · Decisions this session

The full argument is in
[ADR-0082](../adr/0082-every-screen-gets-a-render-and-the-app-module-needed-its-own-jvm.md).

- **The screenshots had to be renders, not device captures.** The obvious way to answer the request
  was to boot the `CfoTest` AVD, drive the app and capture 25 PNGs — which is exactly how
  `AI_Personal_CFO_screens.pdf` was made, and its own README says the result is uncommitted and
  stale the moment a screen changes. Paparazzi baselines are the same pictures *plus* a gate: they
  live in the repository, they are regenerable by anyone, and `verifyPaparazziDebug` fails the build
  when a screen stops matching one. A document built on them cannot quietly stop being true.
- **So coverage had to go first, and the document second.** ADR-0066 closed with the deferral
  "screenshot coverage for the remaining non-critical screens". Twenty screens had no picture
  anywhere — not in a test, not in a document, not in a review — in a project with no emulator. 21
  new test classes, **26 → 115 baselines, 5 → 15 modules**, every `*Screen.kt` plus the lock screen.
- **Light, dark and 200% for every screen**, plus one or two states each chosen for what the screen
  can be *wrong* about: a prompt that became a ₹0 (P-03), a refusal that reads as a blocked action
  (P-07), a citation computed and never drawn (P-02), a warning that vanishes on a dark surface.
- **Fixtures run the real engines wherever a figure appears.** Goals, emergency fund, order of
  operations, allocation and holdings render what the engine actually returned for a stated input —
  the same fixtures their sibling Compose tests use. A screenshot of figures no engine produced
  would freeze an arrangement of numbers the app can never show.
- **Paparazzi stays per-module** (ADR-0066 §2), applied to ten more modules with the reason beside
  each plugin line rather than moved into the feature convention plugin — a later `:feature:*` with
  no screen should not inherit the renderer.
- **No issue number was invented.** Epic 12 ends at 12.5 and nothing reserves 12.6/12.7, so this is
  recorded as an enhancement carrying ADR-0082, the way ADR-0079/0080 were. Every new file cites the
  ADR, not a backlog row that does not exist.

**What this found.**

1. **`:app` could not render at all.** The lock screen's test failed with
   `IllegalStateException: Failed to init Bridge`, then three `UninitializedPropertyAccessException`s
   behind it. Robolectric and layoutlib each bring their own `android.*` runtime and in a shared JVM
   the first one in wins; with 148 tests in `:app` that was never Paparazzi. Run the class alone and
   it passes. Fixed with `forkEvery = 1` in that module — `:app:testDebugUnitTest` goes **~40s →
   ~1m49s**, measured, and paid nowhere else. **The feature modules only avoid this by being
   smaller**, which is luck rather than design and is now written down in both the ADR and the
   testing guide.
2. **The screens document had never existed in a form anyone could regenerate.** `docs/screens/`
   builds two PDFs from `shots/*.png` — 50 phone screenshots that are deliberately not committed.
   The directory's README has always said to capture a fresh set; nobody can, without the AVD and an
   afternoon. `SCREENS.md` is the first picture of this app that comes out of the repository.
3. **The renders are legible proof that the empty states are doing their job.** Rendering them side
   by side is the first time "no accounts yet", "nothing priced yet", "no loans on file" and "not
   consented" could be compared as *pictures* — four screens that must not look like a failed read,
   and that no state test can distinguish from one.

---

## 2 · Flow changed this session

`FLOW.md` §2.29 — the only path in this project that produces a picture of the app:

```
./gradlew verifyPaparazziDebug          inside unitTests ⇒ a visual diff BLOCKS a merge
   26 baselines · 5 modules   →   115 baselines · 15 modules · every screen

:app forks a JVM per test class (forkEvery = 1)
   ⇣ Robolectric and layoutlib each bring an android.* runtime; the first one in wins
     ("Failed to init Bridge") — ADR-0082 §4

the same 115 PNGs are what docs/screens/SCREENS.md embeds
   ⇣ so the screens document cannot go stale without this gate going red

./gradlew :feature:<m>:recordPaparazziDebug     still deliberately MANUAL (ADR-0066)
```

No runtime call path changed: nothing in `:app`'s graph, no new worker, no reordered spine.

---

## 3 · Code changed this session

| Path | What it does now |
|------|------------------|
| `docs/screens/SCREENS.md` (new) | **the deliverable** — 26 screens, 115 renders, what each screen is for, its requirement ids and its other states; built on the committed baselines so it cannot go stale silently |
| `app/src/test/.../LockScreenshotTest.kt` (new) | 4 baselines — the gate that must show nothing, locked and locked out |
| `app/build.gradle.kts` | `forkEvery = 1`, so Paparazzi can start in a module full of Robolectric tests |
| `feature/accounts/src/test/.../{Accounts,AccountEditor,Holdings,Allocation}ScreenshotTest.kt` (new) | 17 baselines — the list, the type-specific editor, XIRR rows, the flagged split |
| `feature/transactions/src/test/.../{Transactions,ReceiptReview,SmsDrafts}ScreenshotTest.kt` (new) | 12 baselines — the paged ledger, the scan review and its duplicate warning, the opt-in drafts |
| `feature/settings/src/test/.../{Settings,Consents,Erase}ScreenshotTest.kt` (new) | 12 baselines — the backup warning, the consent ledger, the two barriers before erasure |
| `feature/advisor/src/test/.../SimulatorsScreenshotTest.kt` (new) | 5 baselines — both comparisons and the "nothing was paid" line |
| `feature/dashboard/src/test/.../OrderOfOperationsScreenshotTest.kt` (new) | 4 baselines — all eight stages, in both shapes the engine produces |
| `feature/goals/src/test/.../{Goals,GoalDetail}ScreenshotTest.kt` (new) | 8 baselines — the waterfall, and evidenced versus claimed progress |
| `feature/{budgets,categories,chat,emergencyfund,market,vehicle}/src/test/.../*ScreenshotTest.kt` (new) | 27 baselines — bands, the taxonomy and its sheet, an answer and a refusal, the evidence panel, a scored instrument, a vehicle's predictions |
| 10 × `feature/*/build.gradle.kts` | Paparazzi applied per module, with the reason beside the line |
| 89 × `*/src/test/snapshots/images/*.png` (new) | the committed baselines |
| `docs/screens/build_screens_pdf.py` (new) | prints `SCREENS.md` to `SCREENS.pdf` with Chrome headless — asked for after the Markdown landed; the 89 "also recorded" links become labelled thumbnails, so the PDF carries all 115 renders rather than 26 pictures and 89 dead links |
| `docs/screens/SCREENS.pdf` (new) | 31 pages, 8.2 MB — the document as one file to send or print |
| `docs/adr/0082-…` (new) | why coverage went to every screen, why the document is built on it, why `:app` needed its own JVM |
| `docs/testing/screenshot-tests.md` | the coverage table is now 15 modules, plus what to do when a render dies with "Failed to init Bridge" |
| `docs/screens/README.md` | names `SCREENS.md` first, and says which document is the one that cannot go stale |
| `DECISIONS.md`, `FLOW.md` §2.29 | the records |
