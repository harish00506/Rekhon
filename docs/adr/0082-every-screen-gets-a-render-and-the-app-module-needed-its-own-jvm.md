<!--
  Why:  CLAUDE.md §5 — any decision or deviation from the SRS needs an ADR.
  What: ADR-0082 — screenshot coverage extended from five modules to fifteen so every screen in
        the app has a committed render, the screens document built from those renders, and the
        application module's JVM-sharing failure that had to be fixed to get the lock screen in.
  Result: a reader can see why coverage went from "the critical flows" to "every screen", what the
          renders are used for beyond the diff, and why :app forks a JVM per test class.
  Changelog: 2026-10-17 — Created.
-->

# ADR-0082 — Every screen gets a render, and the app module needed its own JVM

**Status:** Accepted · **Date:** 2026-10-17 · **Extends:** [ADR-0066](0066-screenshot-coverage-reaches-the-critical-screens-and-recording-is-never-automatic.md) · **SRS:** §21.5 · **Rules:** P-02, P-03, P-07 · **Issue:** — enhancement, no issue file (the deferral ADR-0066 closes with)

## Context

[ADR-0066](0066-screenshot-coverage-reaches-the-critical-screens-and-recording-is-never-automatic.md)
took screenshot coverage to 26 baselines across five modules — the design-system gallery, the
dashboard, and the three flows `CLAUDE.md` §4 calls critical. It closed with a deferral stated
plainly: *"screenshot coverage for the remaining non-critical screens"*.

Two things then made that deferral worth closing.

1. **There is still no emulator in this project.** A render is the only way anyone sees a screen
   before it ships, so twenty screens had no picture anywhere — not in a test, not in a document,
   not in a review.
2. **The one document that does show the app cannot be trusted to be current.** `docs/screens/`
   builds `AI_Personal_CFO_screens.pdf` from `shots/*.png`: device screenshots that are **not
   committed**, captured by hand on an emulator, and stale the moment a screen changes. Its own
   README says so. A document whose pictures nobody can regenerate from the repository is a
   document that quietly stops being true.

## Decision

### 1 · Every screen gets a render, in the three configurations

21 new screenshot tests across ten modules, taking the project from **26 baselines in 5 modules to
115 in 15**. Every `*Screen.kt` in `:feature:*` plus the lock screen in `:app` now has at least
light, dark and 200%-font renders, and most have one or two further states — the empty invitation,
the refusal, the flagged case, the warning.

The states were not chosen for variety. Each extra render is one the screen can be *wrong* in a way
nothing else catches: a prompt that became a ₹0 (P-03), a refusal that reads as a blocked action
(P-07), a citation that is computed and never drawn (P-02), a warning that vanishes on a dark
surface.

**Fixtures come from the real engines wherever a figure appears.** The goals, emergency-fund,
order-of-operations and allocation tests run the actual engine over an input and render its answer,
as the sibling Compose tests do. A screenshot of a figure no engine produced is a screenshot of
nothing, and it would freeze an arrangement of numbers the app can never show.

### 2 · The renders are also the screens document

`docs/screens/SCREENS.md` is built directly on the committed baselines: 25 screens and the
component gallery, each with its
picture, what it is for, its requirement ids, and links to its other states. Because the pictures
are baselines, **the document cannot go stale without the build going red** — `verifyPaparazziDebug`
is inside `unitTests`.

This is deliberately *not* a replacement for `AI_Personal_CFO_screens.pdf`, which is a prose-led
walk through the app with a page per screen and is still built from device captures. The two answer
different questions: the PDF is what you send someone, the Markdown is what is true today.

### 3 · Paparazzi stays per-module, and now applies to ten more

ADR-0066 §2 kept Paparazzi out of the feature convention plugin so a module only pays the
renderer's cost if it needs it. That reasoning held while five modules of fifteen had screens worth
freezing; it holds differently now that every feature module has one. The plugin line was added to
each module with the comment saying why, rather than moved into the convention plugin, because the
convention plugin would also apply it to `:feature:*` modules added later that may have no screen
at all — and inheriting a gate you did not choose is the thing ADR-0066 was avoiding.

### 4 · `:app` forks a JVM per test class

The lock screen lives in `:app`, and its render failed there with `IllegalStateException: Failed to
init Bridge` — then three `UninitializedPropertyAccessException`s behind it, which is what Paparazzi
does once its session has failed to start.

The cause is that **Robolectric and layoutlib both bring their own `android.*` runtime, and in a
shared JVM whichever gets there first wins.** `:app` runs 148 tests, many of them Robolectric, and
one of them always initialises the Android runtime before the screenshot class is reached. Run the
screenshot class alone and it passes; run it after the others and the Bridge cannot start. The
feature modules are smaller and happen not to collide — which is luck, not design, and is worth
writing down because the next module to grow will hit the same wall.

`tasks.withType<Test>().configureEach { forkEvery = 1 }` in `:app` gives each test class its own
JVM. The cost is measured, not guessed: `:app:testDebugUnitTest` goes from **~40s to ~1m49s**, paid
only in that module. The alternative — no render of the first screen every user meets — is worse.

## Alternatives rejected

| Alternative | Why not |
|---|---|
| Leave coverage at the five critical modules | Twenty screens with no picture anywhere, in a project with no emulator. ADR-0066 deferred this; it did not argue against it. |
| Capture device screenshots on the `CfoTest` AVD instead | Not committed, not reproducible, and not checked by anything — which is exactly why the PDF's own README warns that its pictures go stale. The renders are both the document *and* the gate. |
| Build the document from the PDF's prose | The PDF is built by a 44 KB Python script from screenshots nobody has. The Markdown is built from files in the repository. |
| Put Paparazzi in the feature convention plugin | A later `:feature:*` module with no screen would inherit the renderer anyway (ADR-0066 §2). |
| One screenshot class per module instead of per screen | The diff review is per screen — "which baseline moved and why" is answerable when the class names the screen. |
| Skip the lock screen's render | It is the first screen every user sees, and the only one whose correctness claim is *that nothing is on it*. |
| Make `:app` fork only for the screenshot class | Gradle's `forkEvery` counts classes, not names them. A filtered second test task would hide the screenshot run from `verifyPaparazziDebug`. |
| Drop `:app`'s Robolectric tests to the module below | They test the application module's own behaviour — the FAB, the secure window, language switching. Moving them to dodge a JVM conflict would move what they prove. |

## Consequences

- **115 committed baselines across 15 modules**; a visual diff in any of them blocks a merge.
- Every screen in the app is visible to a reviewer without a device, from the repository.
- `docs/screens/SCREENS.md` is current by construction, and says so with the command that counts
  the renders.
- `:app`'s unit tests take about a minute longer. Nothing else in the build changed.
- **`SCREENS.pdf` is printed from `SCREENS.md`, not written separately** (`docs/screens/build_screens_pdf.py`, Chrome headless). One source, so the sendable file cannot say something the checked document does not. Its "also recorded" rows become thumbnails, because a link to a path on somebody else's disk is not a picture.
- **Not covered, deliberately:** locale renders for anything but the dashboard (ADR-0066 made that
  trade and it still holds), and the sheets and sections that are not whole screens — the filter
  sheet, the transaction detail sheet, the category editor sheet is covered only as part of its
  screen. They are reached from a screen that is covered, and freezing every sheet separately would
  multiply baselines faster than it multiplies signal.
